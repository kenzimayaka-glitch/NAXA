import {completePossession} from './proof.mjs'
import {execFileSync} from 'node:child_process'
import {randomBytes,createHash,randomUUID,createPublicKey,generateKeyPairSync,sign} from 'node:crypto'
import {DatabaseSync} from 'node:sqlite'
const ok=x=>{if(!x)throw Error('assertion')}
const rejected=async f=>{let denied=false;try{await f()}catch{denied=true}ok(denied)}
const rnd=()=>randomBytes(32).toString('base64url')
const hash=x=>createHash('sha256').update(x).digest('hex')
const stage=(phase,input)=>{
  const args=['shell','am','instrument','-w','-r','-e','phase',phase]
  if(input)args.push('-e','message',Buffer.from(JSON.stringify(input)).toString('base64url'))
  args.push('org.example.signinlab.test/androidx.test.runner.AndroidJUnitRunner')
  let out
  try{out=execFileSync('adb',args,{encoding:'utf8',timeout:40000,stdio:'pipe'})}
  catch{throw Error('instrumentation bridge')}
  const val=out.match(/lab_value=([0-9a-zA-Z_-]+)/)
  if(!val||!out.includes('OK (1 test)')){
    console.log('SIGNIN failure',phase,(out.match(/(?:InstallationPossession|KeyFlowTest).kt:\d+/g)||[]).slice(0,5))
    throw Error('emulator')
  }
  return val[1]
}
const release={packageName:'org.example.signinlab.test',versionCode:20,certificateSha256:'a'.repeat(64),apkSha256:'b'.repeat(64)}
const identity={...release,actor:randomUUID(),app:randomUUID(),organization:randomUUID()}
const secret=rnd(),site=randomUUID()
const db=new DatabaseSync(':memory:')
db.exec('create table declarations (event text primary key, amount integer, state text, operator_verified integer)')
let saved=null,active=null,mandate=null,flags={role:true,member:true,blocked:false,activated:true,risk:false,entitled:true,retracted:false,app:true}
const trusted=()=>ok(flags.member&&flags.app&&flags.activated&&!flags.blocked&&!flags.risk&&!flags.retracted)
const pending=new Map()
const hold=(state,profile)=>{
 const ticket=rnd(),challenge={requestHash:rnd(),expiresAt:Date.now()+90000}
 pending.set(hash(ticket),{...state,profile,challenge})
 return {ticket,profile,...challenge}
}
const ports={
 appCode:'demo',hold,
 commit(mode,x){
   trusted()
   ok(x.actor===identity.actor&&x.app===identity.app&&x.organization===identity.organization&&x.proofExpiresAt>Date.now())
   if(!saved){ok(mode==='bind'&&x.first);saved={fingerprint:x.fingerprint,pem:x.pem}}
   else ok(!x.first&&x.pem===saved.pem&&x.fingerprint===saved.fingerprint)
   if(mode==='renew')ok(active.sid===x.session&&active.proofId===x.previousProof)
   active={sid:x.session,proofId:x.proofId}
   return mode==='renew'?{remember_until:mandate.until}:true
 },
 workspace(token){trusted();active.hash=hash(token);return {actor:identity.actor,app_id:identity.app,app_code:'demo',sites:[site],billing_orgs:[]}},
 remember(){mandate={until:Date.now()+86400000};return {remember_until:mandate.until}}
}
function login(fp,pass=secret,version=20){
 trusted()
 ok(pass===secret&&version===20&&(saved?fp===saved.fingerprint:fp==='new'))
 const context={...identity,session:randomUUID(),first:!saved,...(saved||{fingerprint:fp})}
 return hold({identity:context,token:rnd(),refresh:rnd(),rememberNew:true},saved?'key-login':'key-enroll')
}
function resume(refresh){
 trusted();ok(mandate && hash(refresh)===mandate.value);mandate.value=null
 return hold({identity:{...identity,...saved,session:active.sid,previousProof:active.proofId,first:false},
   token:rnd(),refresh:rnd(),resume:true,rememberUntil:mandate.until},'key-resume')
}
async function finish(ch,reply){
 const id=hash(ch.ticket),state=pending.get(id)
 pending.delete(id)
 ok(state)
 const result=await completePossession(state,reply,release,ports)
 if(result.refresh_token)mandate.value=hash(result.refresh_token)
 return result
}
function android(ch){return JSON.parse(Buffer.from(stage('sign',ch),'base64url'))}
function declare(token,target,event){
 trusted()
 ok(active.hash===hash(token)&&site===target&&flags.role&&flags.entitled)
 db.prepare("INSERT INTO declarations VALUES (?,450,'needs_review',0) ON CONFLICT DO NOTHING").run(event)
 return db.prepare('select * from declarations where event=?').get(event)
}
let created=false
try{
 await rejected(()=>login('new',rnd()))
 await rejected(()=>login('new',secret,19))
 for(const name of ['activated','member','app']){
  flags[name]=false;await rejected(()=>login('new'));flags[name]=true
 }
 const one=login('new')
 const fp=stage('create');created=true
 const enrollment=android(one)
 const two=await finish(one,enrollment)
 ok(two.profile==='key-login'&&!two.access_token)
 await rejected(()=>finish(one,enrollment))
 const proof=android(two),session=await finish(two,proof)
 ok(saved.fingerprint===fp && session.access_token && session.actor===identity.actor)
 const event=randomUUID(),row=declare(session.access_token,site,event)
 ok(row.state==='needs_review'&&row.operator_verified===0&&row.amount===450)
 declare(session.access_token,site,event)
 ok(db.prepare('select count(*) n from declarations').get().n===1)
 console.log('SIGNIN first_login=ok no_attestation_extension=true normal_workspace=yes declaration=needs_review amount=450 duplicate=one operator_verified=0')
 await rejected(()=>finish(two,proof))
 await rejected(()=>login(hash('other')))
 await rejected(()=>declare(session.access_token,randomUUID(),event))
 for(const name of ['role','entitled']){
    flags[name]=false;await rejected(()=>declare(session.access_token,site,randomUUID()));flags[name]=true
 }
 const res=resume(session.refresh_token)
 const next=await finish(res,android(res))
 ok(next.refresh_token!==session.refresh_token&&next.remember_until===session.remember_until)
 await rejected(()=>resume(session.refresh_token))
 await rejected(()=>declare(session.access_token,site,event))
 ok(declare(next.access_token,site,event).amount===450)
 console.log('SIGNIN rotation=ok deadline=unchanged old_refresh_and_access=denied role_site_offer_account_version_installation=denied')
 const known=login(fp)
 const knownReply=android(known)
 const fresh=await finish(known,knownReply)
 ok(fresh.access_token && saved.fingerprint===fp)
 const again=login(fp)
 await rejected(()=>finish(again,knownReply))
 const changed=login(fp)
 await rejected(()=>finish(changed,{...android(changed),attested:true}))
 const stale=login(fp)
 const held=android(stale)
 flags.blocked=true
 await rejected(()=>finish(stale,held))
 for(const name of ['blocked','risk','retracted']){
    flags[name]=true;await rejected(()=>login(fp));await rejected(()=>declare(fresh.access_token,site,event));flags[name]=false
 }
 ok(db.prepare('select count(*) n from declarations').get().n===1)
 console.log('SIGNIN known_key_reused=yes stale_signature_replay=denied extra_flag=denied revocation_in_flight=denied risk_and_release_withdrawal=denied')
}finally{
 db.close();if(created)ok(stage('delete')==='done')
 console.log('SIGNIN cleanup='+created)
}
