// Only the local GoTrue and PostgREST containers belonging to this runner.
import { readFileSync } from 'node:fs'
import { createServer } from 'node:https'
import { request } from 'node:http'
import assert from 'node:assert/strict'
const base='http://127.0.0.1:54321', e=process.env
assert.equal(e.API_URL,base)
assert.equal(e.GITHUB_REPOSITORY,'kenzimayaka-glitch/NAXA')
assert.equal(e.GITHUB_ACTIONS,'true')
if(process.argv[2]==='seed'){
  for(const i of [1,2]){
    const res=await fetch(base+'/auth/v1/admin/users',{method:'POST',redirect:'error',
      headers:{apikey:e.SERVICE_ROLE_KEY, Authorization:'Bearer '+e.SERVICE_ROLE_KEY,'Content-Type':'application/json'},
      body:JSON.stringify({email:'ns'+i+'@example.test',password:e['NS_PASSWORD_'+i],email_confirm:true})})
    assert.equal(res.ok,true,'local Auth fixture '+res.status)
  }
}else if(process.argv[2]==='probe'){
  const requestLogin=async (password)=>fetch(base+'/functions/v1/naxa-services-auth',{
    method:'POST',redirect:'error',headers:{apikey:e.ANON_KEY,Authorization:'Bearer '+e.ANON_KEY,'Content-Type':'application/json'},
    body:JSON.stringify({action:'login',app_code:'naxa-services',identifier:'NS-TEST1',password,
      device:{installation_id:'preflight',platform:'android',label:'Jobly QA'}})})
  const denied=await requestLogin('invalid')
  assert.equal(denied.status,401,'incorrect credentials '+denied.status)
  const ok=await requestLogin(e.NS_PASSWORD_1)
  assert.equal(ok.status,200,'isolated gateway '+ok.status)
  const {access_token,account}=await ok.json()
  assert.equal(account.active_site_ids.length,1)
  assert.equal(account.accepted_legal_documents.length,2)
  const verified = await fetch(base+'/auth/v1/user',{headers:{apikey:e.ANON_KEY,Authorization:'Bearer '+access_token}})
  assert.equal(verified.status,200,'GoTrue must validate the session')
  const unauth=await fetch(base+'/functions/v1/naxa-services-auth',{method:'POST',redirect:'error',
    headers:{apikey:e.ANON_KEY,Authorization:'Bearer '+e.ANON_KEY,'Content-Type':'application/json'},
    body:JSON.stringify({app_code:'naxa-services',action:'subscription_access'})})
  assert.equal(unauth.status,403,'anonymous access must be refused')
  const access=await fetch(base+'/functions/v1/naxa-services-auth',{method:'POST',redirect:'error',
    headers:{apikey:e.ANON_KEY,Authorization:'Bearer '+access_token,'Content-Type':'application/json'},
    body:JSON.stringify({app_code:'naxa-services',action:'subscription_access'})})
  assert.equal(access.status,200)
  assert.equal((await access.json()).subscription_access.access_reason,'trial')
  console.log('Local GoTrue, account, organization, session, trial and denial verified')
}else if(process.argv[2]==='relay'){
  const read=name=>readFileSync(e.RUNNER_TEMP+'/'+name)
  createServer({key:read('ns.key'),cert:read('ns.crt')},(req,res)=>{
    if(!/^\/(?:rest|functions)\/v1\//.test(req.url)){res.writeHead(404);res.end();return}
    const upstream=request({hostname:'127.0.0.1',port:54321,path:req.url,method:req.method,headers:{...req.headers,host:'127.0.0.1:54321'}},r=>{
      res.writeHead(r.statusCode,r.headers);r.pipe(res)
    })
    upstream.on('error',()=>{res.writeHead(502);res.end()})
    req.pipe(upstream)
  }).listen(18443,'127.0.0.1')
}
