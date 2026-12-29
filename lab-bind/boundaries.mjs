// Synthetic boundary cases, no device, user or app credential.
import {isolated,hash} from './authority.mjs';
import {generateKeyPairSync,sign,randomUUID} from 'node:crypto';
import assert from 'node:assert/strict';
function instance(){
  let t=100;
  const engine=isolated(()=>t);
  const pair=generateKeyPairSync('ec',{namedCurve:'prime256v1'});
  const pub=pair.publicKey.export({format:'der',type:'spki'});
  const device=randomUUID();
  const rpc=engine.handle;
  assert.equal(rpc({op:'offer',device,spki:pub.toString('base64')}).state,'untrusted');
  engine.facts.enabled=true;
  engine.facts.eligible=true;
  engine.approve(device,hash(pub));
  const grant=engine.identity();
  function begin(purpose='BIND',credential=grant){
    const challenge=rpc({op:'start',purpose,device,credential});
    if(!challenge.ok)return null;
    const b=JSON.parse(challenge.body);
    const proof=sign("sha256",Buffer.from(challenge.body),pair.privateKey).toString("base64");
    return {b,request:{op:'finish',nonce:b.nonce,proof}};
  }
  return {engine,begin,rpc,tick:x=>{t=100+x}};
}
const deny=r=>assert.deepEqual(r,{ok:false});
for(const delta of [29999,30000,30001,75000,-1]){
  const x=instance();x.tick(29998);const {b,request}=x.begin();
  assert.equal(b.expires-b.issued,2);
  x.tick(delta);
  const answer=x.rpc(request);
  if(delta===29999)assert.equal(answer.profile,'possession-only');
  else deny(answer);
  deny(x.rpc(request));
  x.engine.close();
}
{
  const x=instance();x.tick(30000);assert.equal(x.begin(),null);x.engine.close()
}
console.log("BOUND expiry_start=1 expiry_final=4 last_ms=1 replay=5");
for(const change of [r=>({...r,extra:true}),r=>({...r,proof:null}),r=>({...r,proof:""}),r=>({...r,proof:"!".repeat(1025)})]){
  const x=instance();const {request}=x.begin();
  deny(x.rpc(change(request)));deny(x.rpc(request));x.engine.close();
}
console.log("BOUND malformed=4 consumed=4");
for(const field of ['scope','member','active','riskClear','independent','verifiedAccount','setupComplete']){
  const x=instance();const s=x.rpc(x.begin().request);assert.equal(s.profile,"possession-only");
  const r=x.begin("RESUME",s.receipt);
  const prior=x.engine.facts.epoch;
  x.engine.policyChange(field,false);x.engine.policyChange(field,true);
  assert.equal(x.engine.facts.epoch,prior+2);
  assert.equal(x.engine.facts.revoked,false);
  deny(x.rpc(r.request));
  assert.equal(x.begin("RESUME",s.receipt),null);
  assert.equal(x.engine.summary().generation,1);
  x.engine.close();
}
console.log("BOUND restored_rights=7 old_pending_rejected=7 old_session_rejected=7");
