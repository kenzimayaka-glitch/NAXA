import {verifyPossession} from './proof.mjs'
import {randomBytes,createHash,generateKeyPairSync,sign} from 'node:crypto'
const ok=x=>{if(!x)throw Error('assertion')}
const pair=generateKeyPairSync('ec',{namedCurve:'prime256v1'})
const der=pair.publicKey.export({format:'der',type:'spki'})
const pem=pair.publicKey.export({format:'pem',type:'spki'})
const fingerprint=createHash('sha256').update(der).digest('hex')
const tuple={packageName:'fixture.invalid',versionCode:20,certificateSha256:'c'.repeat(64),apkSha256:'b'.repeat(64)}
const identity={...tuple,fingerprint,pem,first:false}
const challenge={requestHash:randomBytes(32).toString('base64url'),expiresAt:91000}
const profile='key-login'
const msg=['INSTALLATION-POSSESSION-V1',profile,challenge.requestHash,challenge.expiresAt,tuple.packageName,tuple.versionCode,tuple.certificateSha256,tuple.apkSha256,fingerprint].join('\n')
const proof={installationSignature:sign('sha256',Buffer.from(msg),pair.privateKey).toString('base64url'),publicKey:der.toString('base64url')}
const good={profile,challenge,identity,proof}
for(const time of [1000,90999])ok((await verifyPossession(good,tuple,()=>time)).fingerprint===fingerprint)
let n=0
const deny=async(o,v=tuple,t=1000)=>{
 try{await verifyPossession(o,v,()=>t)}catch{n++;return}
 throw Error('unexpected approval')
}
await deny(good,tuple,91000)
await deny(good,tuple,999)
await deny({...good,profile:'key-resume'})
await deny({...good,identity:{...identity,fingerprint:'c'.repeat(64)}})
await deny({...good,identity:{...identity,pem:'wrong'}})
await deny({...good,proof:{...proof,certificateChain:[]}})
await deny({...good,proof:{...proof,installationSignature:proof.installationSignature+'='}})
for(const patch of [{apkSha256:'a'.repeat(64)},{certificateSha256:'a'.repeat(64)},{versionCode:19},{packageName:'different'}]){
 await deny({...good,identity:{...identity,...patch}},{...tuple,...patch})
}
console.log('SIGNIN legacy_pem_match=ok boundaries=ok changed_signature_contexts_denied='+n)
