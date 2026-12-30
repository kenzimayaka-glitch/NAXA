import { completePossession } from './lab-signin/proof.mjs'
import {generateKeyPairSync, randomBytes, createHash, sign} from 'node:crypto'
import assert from 'node:assert/strict'
const hex=b=>createHash('sha256').update(b).digest('hex')
const rel={packageName:'example.fixture',versionCode:20,certificateSha256:hex('fixture-label'),apkSha256:hex('fixture-content')}
const counts={}
// No datastore, device, actual account, app signing key, network or provider.
async function open(user,event){
 const {publicKey,privateKey}=generateKeyPairSync('ec',{namedCurve:'prime256v1'})
 const der=publicKey.export({format:'der',type:'spki'})
 const identity={...rel,actor:user.id,organization:user.org,session:'test',app:'point',pem:publicKey.export({type:'spki',format:'pem'}).toString(),fingerprint:hex(der)}
 const challenge={requestHash:randomBytes(32).toString('base64url'),expiresAt:Date.now()+60000}
 const profile='key-login'
 const message=['INSTALLATION-POSSESSION-V1',profile,challenge.requestHash,challenge.expiresAt,rel.packageName,rel.versionCode,rel.certificateSha256,rel.apkSha256,identity.fingerprint].join('\n')
 const proof={publicKey:der.toString('base64url'),installationSignature:sign('sha256',Buffer.from(message),privateKey).toString('base64url')}
 const trace=[]
 const ports={appCode:'point',async commit(kind,data){
   trace.push(kind)
   assert.equal(data.actor,user.id);assert.equal(data.organization,user.org)
   return event!=='closed'
 },async workspace(){
   trace.push('read')
   if(event==='unavailable')throw Error('offline')
   return {actor:event==='actor-change'?'other':user.id,app_id:event==='app-change'?'other':'point',app_code:'point',
     sites:event==='incomplete'?null:user.sites,billing_orgs:user.owner?[user.org]:[]}
 }}
 const task=completePossession({identity,challenge,profile,token:'fixture'},proof,rel,ports)
 if(event==='ok') assert.deepEqual(await task,{actor:user.id,access_token:'fixture'})
 else await assert.rejects(task,event==='unavailable'?/offline/:/POSSESSION_DENIED/)
 assert.deepEqual(trace,event==='closed'?['bind']:['bind','read'])
}
// Independent expected-value model. Not the Android client or the SQL implementation.
function pilot(user,locale){
 const ledger=new Map(),sites={A:{cash:31000,float:22000,stock:8},B:{cash:19000,float:8000,stock:3}}
 const initial=structuredClone(sites)
 const site=user.sites.at(-1),s=sites[site],base=initial[site]
 const allowed=(org,key)=>org===user.org && user.sites.includes(key)
 let consent=true,available=true
 const read=(org,key)=>allowed(org,key)&&consent&&user.owner?['fixture-card']:[]
 const run=(id,org,key,q,fee)=>{
   if(!allowed(org,key)||!available||!Number.isSafeInteger(q)||q<=0)return 'refused'
   const row=JSON.stringify([org,key,user.id,q,fee])
   if(ledger.has(id))return ledger.get(id).row===row?'duplicate':'conflict'
   const x=sites[key]
   if(q>x.stock)return 'short'
   x.stock-=q;x.cash+=q*525+fee
   ledger.set(id,{row,key,total:q*525+fee})
   return 'recorded'
 }
 assert.equal(run('1','foreign',site,2,75),'refused')
 assert.equal(run('1',user.org,'outside',2,75),'refused')
 if(user.sites.length===1)assert.equal(run('1',user.org,site==='A'?'B':'A',1,0),'refused')
 assert.equal(run('1',user.org,site,9,0),'short')
 available=false;assert.equal(run('1',user.org,site,2,75),'refused')
 assert.deepEqual(sites,initial);assert.equal(ledger.size,0)
 available=true
 assert.equal(run('1',user.org,site,2,75),'recorded')
 assert.equal(run('1',user.org,site,2,75),'duplicate')
 assert.equal(run('1',user.org,site,1,75),'conflict')
 assert.equal(ledger.size,1)
 assert.equal(s.cash,base.cash+1125);assert.equal(s.float,base.float);assert.equal(s.stock,base.stock-2)
 assert.equal(ledger.get('1').total,1125)
 const receipt=new Intl.NumberFormat(locale,{maximumFractionDigits:0}).format(ledger.get('1').total)
 const value=receipt.replace(/[^0-9٠-٩]/gu,'').replace(/[٠-٩]/gu,d=>String(d.charCodeAt(0)-1632))
 assert.equal(value,'1125')
 assert.equal(read(user.org,site).length,Number(user.owner));assert.deepEqual(read('foreign',site),[])
 consent=false;assert.deepEqual(read(user.org,site),[])
 const other=site==='A'?'B':'A'
 assert.deepEqual(sites[other],initial[other])
 if(user.sites.length===2)assert.equal(sites.A.cash+sites.B.cash,51125)
 const invoice=ledger.get('1')
 ledger.set('2',{key:site,total:-1050,original:'1'});s.cash-=1050;s.stock+=2
 assert.equal(invoice.total,1125);assert.equal(s.cash,base.cash+75)
 assert.equal(s.stock,base.stock);assert.equal(s.float,base.float)
 assert.equal([...ledger.values()].reduce((n,x)=>n+x.total,0),75)
}
for(const [mode,profiles] of Object.entries({solo:['A'],team:['A','A'],multi:['AB','A','B']})){
 for(const [i,scope] of profiles.entries()){
   const user={org:mode,id:mode+i,owner:i===0,sites:[...scope]}
   for(const event of ['ok','closed','actor-change','app-change','incomplete','unavailable']){
     await open(user,event);counts[event]=(counts[event]||0)+1
   }
   for(const locale of ['fr-FR','en-GB','ar-EG'])pilot(user,locale)
   console.log('PROFILE',mode,i,'module=6 model=3')
 }
}
assert.equal(Object.values(counts).reduce((x,y)=>x+y,0),36)
console.log('MODULE',JSON.stringify(counts),'ORACLE 18; no Android/UI or database execution')
