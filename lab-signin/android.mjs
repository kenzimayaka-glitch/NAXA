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
const proof=ch=>JSON.parse(Buffer.from(stage('sign',ch),'base64url'))
let count=0,saved=null
const hold=(state,profile)=>({state,profile,challenge:{requestHash:rnd(),expiresAt:Date.now()+90000}})
const actor=randomUUID(),app=randomUUID()
const ports={hold,appCode:'demo',commit(mode,x){ok(!saved&&mode==='bind');saved=x;count++;return true},
 workspace(){return {actor,app_id:app,app_code:'demo',sites:[1],billing_orgs:[]}}}
const start=fingerprint=>{ok(!saved);return hold({token:rnd(),identity:{...release,actor,app,session:randomUUID(),
 organization:randomUUID(),first:true,fingerprint}},'key-enroll')}
const complete=(x,p)=>completePossession({...x.state,profile:x.profile,challenge:x.challenge},p,release,ports)
const answer=x=>proof({profile:x.profile,...x.challenge})
const initial=start('new'),fp=stage('create')
try{
 const attempt=await complete(initial,answer(initial))
 ok(attempt.profile==='key-login'&&!saved)
 for(let i=0;i<2;i++){
   const retry=start(fp)
   const reply=answer(retry)
   ok(!saved)
   const next=await complete(retry,reply)
   ok(!saved&&next.profile==='key-login'&&next.state.identity.fingerprint===fp)
 }
 const other=start(hash('someone else'))
 await rejected(()=>complete(other,answer(other)))
 const retry=start(fp)
 const approved=await complete(retry,answer(retry))
 ok((await complete(approved,answer(approved))).actor===actor)
 ok(saved.fingerprint===fp && count===1)
 await rejected(()=>start(fp))
 console.log('SIGNIN interrupted_before_commit=3 unchanged_public_key=yes foreign_key=denied binds=1 repeat_enrollment=denied')
}finally{
 ok(stage('delete')==='done');console.log('SIGNIN cleanup=true')
}
