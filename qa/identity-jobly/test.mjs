import {build} from 'esbuild'
import {randomUUID,randomBytes} from 'node:crypto'
import assert from 'node:assert/strict'
import {createClient} from '@supabase/supabase-js'
import {resolve} from 'node:path'
const url=process.env.API_URL
assert.equal(url,'http://127.0.0.1:54321')
const network=fetch
globalThis.fetch=(path,init)=>{
 if(new URL(path).origin!==url)throw Error('non-local request denied')
 return network(path,init)
}
process.env.NAXA_RATE_LIMIT_SECRET=randomBytes(40).toString('hex')
const client=key=>createClient(url,key,{auth:{persistSession:false,autoRefreshToken:false}})
const admin=client(process.env.SERVICE_ROLE_KEY)
let session,welcome=0
globalThis.fixture={
 admin,
 session:()=>session,
 welcome:()=>{welcome++}
}
const root=resolve(process.env.GITHUB_WORKSPACE,'integration/NAXA/src')
const double={
 'next/server':'export const NextResponse=Response',
 '@/lib/supabase/server':'export const supabaseAdmin=()=>fixture.admin, supabaseServer=()=>fixture.session()',
 '@/lib/email/queue-welcome':'export const queueConfirmedWelcome=fixture.welcome'
}
for(const [name,source] of [['login','api/auth/login'],['callback','auth/callback']]){
 await build({entryPoints:[resolve(root,'app/'+source+'/route.ts')],platform:'node',format:'esm',bundle:true,outfile:name+'.mjs',
  plugins:[{name:'local-only',setup(b){
   b.onResolve({filter:/^(next\/server|@\/lib\/)/},({path})=>path in double?{path,namespace:'fixture'}:{path:resolve(root,path.slice(2)+'.ts')})
   b.onLoad({filter:/.*/,namespace:'fixture'},({path})=>({contents:double[path]}))
  }}]})
}
const {POST}=await import('./login.mjs')
const {GET}=await import('./callback.mjs')
const ok=async op=>{const {error,data}=await op;if(error)throw Error('fixture operation failed '+error.code);return data}
const password=randomBytes(28).toString('hex')
const email='recipient@example.com'
const {user}=await ok(admin.auth.admin.createUser({email,password,email_confirm:true}))
const id=user.id,pharmacy=randomUUID()
const login=async (espace,pass=password,username='candidate')=>{
 session=client(process.env.ANON_KEY)
 return POST(new Request('http://localhost/api/auth/login',{method:'POST',body:JSON.stringify({espace,username,password:pass})}))
}
const profile=values=>ok(admin.from('profiles').update(values).eq('id',id))
await ok(admin.from('profiles').insert({id,username:'candidate',role:'client',actif:true,pharmacie_id:pharmacy}))
await ok(admin.from('pharmacies').insert({id:pharmacy,actif:true}))
assert.equal((await login('client','incorrect')).status,401)
assert.equal((await login('client')).status,200)
assert.deepEqual(await ok(admin.from('qa_switch').select('*')),[{user_id:id,selected:'client'}])
assert.equal((await login('pharmacie')).status,403)
assert.equal((await session.auth.getSession()).data.session,null)
console.log('PASS active client workspace and denied pharmacy access clear local session')
await profile({role:'pharmacie'})
assert.equal((await (await login('auto')).json()).espace,'pharmacie')
await ok(admin.from('pharmacies').update({actif:false}).eq('id',pharmacy))
assert.equal((await login('pharmacie')).status,403)
assert.equal((await session.auth.getSession()).data.session,null)
await profile({actif:false})
assert.equal((await login('auto')).status,403)
await profile({actif:true,role:'client',username:'throttled'})
const limited=await login('auto')
assert.equal(limited.status,429)
assert.equal(limited.headers.get('retry-after'),'30')
await profile({username:'candidate'})
console.log('PASS professional role, suspension, local signout and rate-limit handling')
const agent=await ok(admin.auth.admin.createUser({email:'agent@example.com',password,email_confirm:true}))
await ok(admin.from('support_agents').insert({user_id:agent.user.id,username:'support',status:'active',must_change_password:true}))
assert.deepEqual(await (await login('auto',password,'support')).json(),{ok:true,espace:'support_agent',must_change_password:true})
console.log('PASS separate support identity')
const origin='http://localhost'
const callback=async next=>{
 session=client(process.env.ANON_KEY)
 const {properties}=await ok(admin.auth.admin.generateLink({type:'magiclink',email}))
 const path=new URL('/auth/callback',origin)
 path.searchParams.set('token_hash',properties.hashed_token)
 path.searchParams.set('type','email')
 path.searchParams.set('next',next)
 const result=await GET(new Request(path))
 assert.equal(result.status,302)
 return result.headers.get('Location')
}
for(const type of ['personnel-examen','livreur']){
 const next='/invitation/'+type+'?token='+randomUUID()
 assert.equal(await callback(next),origin+next)
}
assert.equal(await callback('https://outside.invalid'),origin+'/client')
assert.equal(welcome,3)
console.log('PASS GoTrue email confirmations, two invitation routes, default client destination, no outbound mail')