import {randomUUID,randomBytes} from 'node:crypto'
const {API_URL,ANON_KEY,SERVICE_ROLE_KEY}=process.env
const gateway='http://127.0.0.1:8431/'
const origin='https://cotiz.example'
let phase='local services'
const check=(condition,label)=>{if(!condition) throw Error(label);console.log('PASS',label)}
async function send(url,body,headers,method='POST'){
  if(![API_URL,'http://127.0.0.1:8431'].includes(new URL(url).origin))throw Error('nonlocal')
  const r=await fetch(url,{method,redirect:'error',headers:{'Content-Type':'application/json',...headers},body:body===undefined?undefined:JSON.stringify(body)})
  const json=await r.json().catch(()=>null)
  if(url===gateway && r.headers.get('cache-control')!=='no-store')throw Error('cache')
  return {ok:r.ok,status:r.status,data:json}
}
const api=(path,body,method='POST',key=SERVICE_ROLE_KEY,token=key)=>send(API_URL+path,body,{apikey:key,Authorization:'Bearer '+token},method)
const invoke=(action,payload={},token,request_id=randomUUID(),from=origin)=>send(gateway,{action,payload,request_id},{origin:from,...(token?{Authorization:'Bearer '+token}:{})})
async function run(){
  check(API_URL==='http://127.0.0.1:54321' && ANON_KEY && SERVICE_ROLE_KEY,'isolated gateway and services')
  const actor=()=>({phone:'+2370'+String(Math.floor(Math.random()*1e8)).padStart(8,'0'),password:randomUUID()+'Az!',device_id:randomUUID(),name:'fixture',terms_version:'test-only',accept_terms:true})
  const user=[actor(),actor(),actor()]
  const sessions=[]
  phase='registration'
  check((await invoke('register',user[0],undefined,randomUUID(),'https://other.example')).status===403,'foreign origin denied')
  check((await invoke('register',{...user[0],terms_version:'expired'})).status===400,'stale consent denied')
  for(const [i,u] of user.entries()){
    const r=await invoke('register',u)
    phase='register '+i+' status '+r.status
    const token=r.data?.access_token
    check(r.ok && token && r.data.refresh_token,'account and device registered '+i)
    const me=await api('/auth/v1/user',undefined,'GET',ANON_KEY,token)
    check(me.ok && me.data.app_metadata?.application==='cotiz','GoTrue confirms app '+i)
    sessions.push({token,id:me.data.id,refresh:r.data.refresh_token})
  }
  phase='login and refresh'
  const signed=await invoke('login',{...user[0],device_id:randomUUID()})
  check(signed.ok && signed.data.access_token,'login from second device')
  const fresh=await invoke('refresh',{refresh_token:signed.data.refresh_token})
  check(fresh.ok && fresh.data.access_token,'session refreshed through GoTrue')
  const [owner,a,b]=sessions
  const out=await invoke('logout',{},fresh.data.access_token)
  check(out.ok && out.data.state==='signed_out','second device signed out')
  const reused=await invoke('invite_link_list',{group_id:randomUUID()},fresh.data.access_token)
  check([400,401].includes(reused.status) && !reused.data?.access_token,'closed device denied')
  phase='cross-app session'
  const other={email:randomUUID()+'@example.com',password:randomUUID()+'Az!'}
  const seeded=await api('/auth/v1/admin/users',{...other,email_confirm:true,app_metadata:{application:'other'}})
  const theirs=await api('/auth/v1/token?grant_type=password',other,'POST',ANON_KEY)
  check(seeded.ok && theirs.ok && (await invoke('invite_link_list',{},theirs.data.access_token)).status===403,'non-COTIZ GoTrue session denied')
  const kyc=await invoke('kyc_submit',{},owner.token)
  check(kyc.status===403 && kyc.data.error==='kyc_not_enabled','KYC remains locked')
  phase='group fixture'
  async function verify(account,organizer=false){
    const r=await api('/rest/v1/cz_b1_profiles?id=eq.'+account.id,{verified:true,organizer},'PATCH')
    if(!r.ok)throw Error('fixture')
  }
  await verify(owner,true)
  await verify(a)
  const group_id=randomUUID()
  const group=await api('/rest/v1/cz_b1_groups',{id:group_id,creator:owner.id,state:'active',version:1,dossier:{name:'fixture',rules:'demo'}})
  check(group.ok,'test group initialized')
  const invitation=()=>({token:randomBytes(32).toString('hex'),group_id,expires_at:new Date(Date.now()+3600000).toISOString()})
  const offer=invitation()
  phase='invitation'
  const created=await invoke('invite_link_create',offer,owner.token)
  check(created.ok && created.data?.state==='acknowledged','active device can create invitation')
  const direct=await api('/rest/v1/cz_b1_invitation_links?select=id',undefined,'GET',ANON_KEY,a.token)
  check([401,403].includes(direct.status),'direct client access to private invitations denied')
  const pending=await invoke('invite_link_resolve',{token:offer.token},b.token)
  check(pending.ok && pending.data.state==='verification_required' && !pending.data.rules,'unverified user cannot read rules')
  await verify(b)
  const join={token:offer.token,version:1,accept_rules:true}
  for(const member of [a,b]){
    const opened=await invoke('invite_link_resolve',{token:offer.token},member.token)
    check(opened.ok && opened.data.state==='available' && opened.data.rules==='demo' && opened.data.version===1,'invitation and version visible')
  }
  check((await invoke('invite_link_accept',{...join,version:2},a.token)).status===400,'stale invitation version refused')
  check((await invoke('invite_link_accept',{...join,accept_rules:false},a.token)).status===400,'explicit acceptance required')
  phase='concurrent acceptance'
  const attempts=[a,b].map(member=>({member,id:randomUUID()}))
  const results=await Promise.all(attempts.map(({member,id})=>invoke('invite_link_accept',join,member.token,id)))
  const wins=results.filter(r=>r.ok&&r.data?.id===created.data.id&&r.data.state==='acknowledged')
  check(wins.length===1 && results.filter(x=>x.status===400).length===1,'two concurrent acceptances give one winner')
  const winner=attempts[results.findIndex(x=>x.ok)]
  const retry=await invoke('invite_link_accept',join,winner.member.token,winner.id)
  check(retry.ok && retry.data.id===created.data.id,'replay returns original receipt')
  check((await invoke('invite_link_accept',{...join,version:2},winner.member.token,winner.id)).status===409,'conflicting replay denied')
  const closed=await invoke('invite_link_resolve',{token:offer.token},a.token)
  check(closed.status===400,'consumed invitation unavailable')
  phase='revocation'
  const otherOffer=invitation()
  const next=await invoke('invite_link_create',otherOffer,owner.token)
  const revoked=await invoke('invite_link_revoke',{id:next.data.id},owner.token)
  check(next.ok && revoked.ok && revoked.data.id===next.data.id,'unused invitation revoked')
  check((await invoke('invite_link_resolve',{token:otherOffer.token},b.token)).status===400,'revoked invitation unavailable')
}
run().catch(()=>{console.error('Failed phase',phase);process.exitCode=1})
