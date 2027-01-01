// All addresses are reserved. Only Docker-internal connections are permitted.
import {stripTypeScriptTypes} from 'node:module'
import {readFileSync,writeFileSync,existsSync} from 'node:fs'
import {createHmac,randomBytes} from 'node:crypto'
import {createServer} from 'node:https'
import {SMTPServer} from 'smtp-server'
import {simpleParser} from 'mailparser'
import nodemailer from 'nodemailer'
import {createRegistration,signupMail} from './protocol.mjs'
const check=(v,m)=>{if(!v)throw Error(m)}
const nonce=()=>randomBytes(32).toString('hex')
const file=n=>readFileSync(n,'utf8').trim()
const tls={key:file('tls.key'),cert:file('tls.crt'),minVersion:'TLSv1.2'}
const email='pilot@example.invalid', anon=file('anon'), host='https://fixture.invalid'
const route='/functions/v1/tv-signup-v25'
const encode=x=>Buffer.from(JSON.stringify(x)).toString('base64url')
const parts=encode({alg:'HS256',typ:'JWT'})+'.'+encode({role:'service_role',aud:'authenticated',exp:Math.floor(Date.now()/1000)+900})
const admin=parts+'.'+createHmac('sha256',file('secret')).update(parts).digest('base64url')
const env={SUPABASE_URL:host,SUPABASE_ANON_KEY:anon,SUPABASE_SERVICE_ROLE_KEY:admin,
 TV_SIGNUP_PEPPER:nonce(),TV_SMTP_HOST:'inbox',TV_SMTP_USER:nonce(),TV_SMTP_PASSWORD:nonce(),TV_SMTP_FROM:'tv@example.invalid'}
let otp,deliveries=0,stage='boot',reads=0,terms=0,wrong=0,passed=false,handler
process.on('uncaughtException',()=>{console.log('TV27_FAILED',stage);process.exit(1)})
const box=new SMTPServer({...tls,secure:true,logger:false,
 onAuth(a,s,cb){if(s.secure&&a.username===env.TV_SMTP_USER&&a.password===env.TV_SMTP_PASSWORD)cb(null,{user:'test'});else cb(Error('auth'))},
 onRcptTo(a,s,cb){cb(a.address===email?null:Error('recipient'))},
 onData(stream,s,cb){
  simpleParser(stream).then(m=>{
   const codes=m.text.match(/^[0-9]{6}$/gm)
   check(s.secure && codes?.length===1&&!m.subject.includes(codes[0])&&!/https?:/i.test(m.text),'mail')
   otp=codes[0]; deliveries++; cb()
  }).catch(()=>cb(Error('format')))
 }})
await new Promise(resolve=>box.listen(465,'0.0.0.0',resolve))
const net=globalThis.fetch.bind(globalThis)
async function forward(path,options){
 const to=path.startsWith('/rest/v1/rpc/')?'http://rpc:3000':path.startsWith('/auth/v1/')?'http://auth:9999':null
 check(to,'route')
 const r=await net(to+path.replace(/^\/(rest|auth)\/v1/,''),options)
 if(!r.ok)console.log('TV27_SERVICE',path.split('?')[0],r.status)
 return r
}
const request=(url,opt)=>{
 check(url.startsWith(host+'/')&&opt.redirect==='error','origin')
 return forward(url.slice(host.length),opt)
}
const src=stripTypeScriptTypes(file('index.ts')).replace(/^import .*$/gm,'')
function start(conf){
 const deps={createRegistration,signupMail,nodemailer,fetch:request,
   createRemoteJWKSet:()=>null,jwtVerify:()=>{throw Error('excluded')},
   Deno:{env:{get:k=>conf[k]},serve:h=>{handler=h}}}
 Function(...Object.keys(deps),src)(...Object.values(deps))
}
const publicHeaders={'Content-Type':'application/json',apikey:anon}
async function post(payload,expected){
 const r=await handler(new Request(host+route,{method:'POST',headers:publicHeaders,body:JSON.stringify(payload)}))
 const data=await r.json()
 check(r.status===expected&&r.headers.get('cache-control')==='no-store'&&!data.code,'reply')
 if(expected!==200)check(!data.access_token&&!data.id&&!data.challenge,'closed')
 return data
}
const begin={action:'begin',email}
stage='readiness'
for(const key of ['TV_SIGNUP_PEPPER','TV_SMTP_HOST','TV_SMTP_USER','TV_SMTP_PASSWORD','TV_SMTP_FROM']){
 start({...env,[key]:''})
 await post(begin,503)
}
check(deliveries===0,'closed')
console.log('TV27_503_CLOSED_5')
start(env)
stage='first-TLS'
const first=await post(begin,200)
check(deliveries===1&&first.challenge,'first')
writeFileSync('aging','1')
for(let n=0;n<400&&!existsSync('aged');n++)await new Promise(r=>setTimeout(r,150))
stage='expiration'
check(existsSync('aged'),'aged')
await post({action:'verify',email,challenge:first.challenge,code:otp,name:'Pilote',role:'guardian',
 terms:'2026-12-25.1',locale:'fr',accepted:true,password:nonce()+'Z8!'},403)
console.log('TV27_EXPIRED_DENIED')
otp=undefined
stage='android'
const server=createServer(tls,async(req,res)=>{
 try{
  const path=req.url
  const send=(n,b)=>{res.writeHead(n,{'Cache-Control':'no-store','Content-Type':'application/json'});res.end(b)}
  if(path==='/fixture/inbox'&&req.method==='GET'&&otp&&deliveries===2){
    const value=otp;otp=undefined;return send(200,value)
  }
  if(req.headers.apikey!==anon)return send(401,'{}')
  let data='';for await(const part of req)data+=part
  if(path===route&&req.method==='POST'&&req.headers.authorization==='Bearer '+anon){
   const body=JSON.parse(data)
   check(body.email===email,'address')
   if(body.action==='begin'){
    stage='begin'
    check(!body.password&&!body.code,'begin')
    const reply=await post(body,200)
    check(deliveries===2&&otp,'delivery')
    console.log('TV27_ANDROID_TLS_RECEIVED')
    return send(200,JSON.stringify(reply))
   }
   check(body.action==='verify'&&body.accepted&&body.role==='guardian','verify')
   if(!wrong){
    stage='wrong'
    const denied=await post(body,403)
    wrong++
    console.log('TV27_ANDROID_WRONG_DENIED')
    return send(403,JSON.stringify(denied))
   }
   stage='verify'
   const success=await post(body,200)
   check(success.id&&success.access_token,'created')
   stage='reuse'
   await post(body,403)
   console.log('TV27_REUSE_DENIED')
   stage='independent-login'
   const login=await forward('/auth/v1/token?grant_type=password',{headers:publicHeaders,method:'POST',body:JSON.stringify({email,password:body.password})})
   const other=await login.json()
   check(other.user?.id===success.id&&other.user?.email_confirmed_at&&other.access_token,'login')
   console.log('TV27_CONFIRMED_LOGIN')
   passed=true
   return send(200,JSON.stringify(success))
  }
  if(passed&&((path==='/auth/v1/user'&&req.method==='GET')||(path==='/rest/v1/rpc/tv_confirm_terms_v25'&&req.method==='POST'))){
   const r=await forward(path,{headers:{...publicHeaders,authorization:req.headers.authorization},method:req.method,body:data||undefined})
   if(r.ok){if(data)terms++;else reads++}
   if(terms&&reads)writeFileSync('accepted','1')
   return send(r.status,await r.text())
  }
  return send(404,'{}')
 }catch{console.log('TV27_ERROR',stage);res.writeHead(500);res.end('{}')}
})
server.listen(9443,'0.0.0.0',()=>{writeFileSync('ready','1');console.log('TV27_READY')})
