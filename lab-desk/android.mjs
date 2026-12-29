import {execFileSync} from 'node:child_process'
import {generateKeyPairSync,randomBytes,sign,createPublicKey} from 'node:crypto'
import {experiment} from './authority.mjs'

function ok(condition){if(!condition)throw Error('assertion failed')}
const stage=(step,bytes)=>{
 const args=['shell','am','instrument','-w','-r','-e','step',step]
 if(bytes)args.push('-e','challenge',bytes.toString('base64url'))
 args.push('org.example.orderdesk.test/androidx.test.runner.AndroidJUnitRunner')
 let output
 try{output=execFileSync('adb',args,{timeout:30000,encoding:'utf8',stdio:'pipe'})}
 catch{throw Error('lab transport failed')}
 const value=output.match(/desk_proof=([0-9a-zA-Z_-]+)/)
 if(!value || !output.includes('OK (1 test)')){
   console.log('DESK runner_failure',step,(output.match(/DeskTest.kt:\d+/g)||[]).slice(0,3))
   throw Error('test assertion')
 }
 return value[1]
}
const key=()=>generateKeyPairSync('ec',{namedCurve:'prime256v1'})
const issuer=key(),supervisor=key()
const external=(k,c)=>({id:c.id,signature:sign('sha256',c.bytes,k.privateKey)})
const mobile=c=>({id:c.id,signature:Buffer.from(stage('prove',c.bytes),'base64url')})
const token=()=>randomBytes(32).toString('hex')
const operator=createPublicKey({key:Buffer.from(stage('new'),'base64url'),type:'spki',format:'der'})
const d=experiment({operator,authority:issuer.publicKey,reviewer:supervisor.publicKey},Date.now)
try{
 ok(!d.identity())
 d.change('policy',true);d.change('identity',true);d.change('compatibility','EXPLICIT_LIMITED')
 const {permit}=d.finish('IDENTITY',external(issuer,d.identity()))
 const {sid}=d.finish('BIND',mobile(d.bind(permit)))
 const run=req=>d.finish('OPERATE',mobile(d.start(sid,req)))
 ok(run(['HOME']).mode==='SUBMISSION_ONLY')
 ok(run(['LIST']).prices.A===350)
 ok(run(['QUOTE','A',3]).quote===1050)
 const req=['ORDER',token(),'A',3]
 const first=mobile(d.start(sid,req))
 const one=d.finish('OPERATE',first)
 ok(one.state==='PENDING' && d.finish('OPERATE',first)===null)
 ok(run(req).ref===one.ref && d.totals().queued===1)
 const approve=d.decide(one.ref,'ACCEPT')
 const shown=JSON.parse(approve.bytes)[6]
 ok(shown[1]==='clerk' && shown[3]==='labSite' && shown[5][4]===1050 && shown[5][5]==='XAF')
 const independent=external(supervisor,approve)
 ok(d.finish('REVIEW',independent).state==='FOR_PREPARATION')
 ok(d.finish('REVIEW',independent)===null)
 ok(run(['STATE',one.ref]).state==='FOR_PREPARATION')
 console.log('DESK android_quote=1050 signed_retry=one_order separate_approval=preparation_only replays=2_denied')
 const note=run(['NOTE',token(),'OM',450])
 ok(note.state==='PENDING')
 const second=d.decide(note.ref,'ACCEPT')
 ok(JSON.parse(second.bytes)[6][5][4]===450)
 ok(d.finish('REVIEW',external(supervisor,second)).state==='EVIDENCE_REQUIRED')
 ok(run(['STATE',note.ref]).state==='EVIDENCE_REQUIRED')
 console.log('DESK android_deposit_intent=450 evidence_required=yes no_payment_or_cash_endpoint=yes')
 const held=mobile(d.start(sid,['STATE',one.ref]))
 d.change('revoked',true);d.change('revoked',false)
 ok(!d.finish('OPERATE',held) && !d.start(sid,['HOME']))
 const t=d.totals()
 ok(t.queued===2 && t.work===2 && t.denied>=5)
 console.log('DESK android_withdrawal=denied queued='+t.queued+' reviewed='+t.work+' audit_allowed='+t.accepted+' audit_denied='+t.denied)
}finally{
 d.dispose()
 ok(stage('dispose')==='erased')
 console.log('DESK local_test_key_erased=true')
}
