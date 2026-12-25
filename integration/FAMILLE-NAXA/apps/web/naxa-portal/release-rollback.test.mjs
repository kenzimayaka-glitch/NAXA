import test from 'node:test';
import assert from 'node:assert/strict';
import {generateKeyPairSync,sign} from 'node:crypto';
import {admitRelease,admittedCatalogue} from './release-gate.mjs';
import {publicationBlockers,requiredReviews} from './publication-policy.mjs';
// Ephemeral in-memory test fixture only. No release keys, APK or external endpoints.
const {privateKey,publicKey}=generateKeyPairSync('ed25519');
const now=new Date('2026-12-25T04:00:00Z');
const registry={schema:1,authorizedOrigins:['https://example.invalid'],trustedKeys:{fixture:publicKey.export({type:'spki',format:'pem'})},revoked:[],manifests:[]};
const m={id:'test-v1',slug:'zipple',status:'available',approvedAt:'2026-12-20T00:00:00Z',expiresAt:'2026-12-30T00:00:00Z',approvalReference:'fixture approval',qualificationReference:'fixture qualification',web:{url:'https://example.invalid/'}};
const signed=x=>{const payload=JSON.stringify(x);return {keyId:'fixture',payload,signature:sign(null,Buffer.from(payload),privateKey).toString('base64')};};
test('invalid clock, ambiguous IDs and missing evidence block a signed dossier',()=>{
 for(const item of [{id:1},{id:'test-v1 '},{approvalReference:' '},{qualificationReference:{}},{web:{url:'https://example.invalid/a?'}}])
  assert.equal(admitRelease(signed({...m,...item}),registry,now),null);
 assert.equal(admitRelease(signed(m),registry,new Date(NaN)),null);
 assert.throws(()=>admittedCatalogue({...registry,manifests:[signed(m),signed({...m,slug:'bootik'})]},['zipple','bootik'],now));
});
test('return to a known approved version while rejecting the revoked replacement',()=>{
 const media={assets:[{rights:'existing-commercial-approved'}]};
 const approvals=Object.fromEntries(requiredReviews.map(id=>[id,{reference:'fixture'}]));
 const catalogue=v=>admittedCatalogue({...registry,revoked:['test-v2'],manifests:[signed(v)]},['zipple'],now);
 assert.throws(()=>catalogue({...m,id:'test-v2'}));
 const previous=catalogue(m);
 assert.equal(previous.get('zipple').id,m.id);
 const blockers=a=>publicationBlockers({approvals:a},media,previous,[{slug:'zipple'}]);
 assert.deepEqual(blockers(approvals),[]);
 for(const id of requiredReviews)assert.deepEqual(blockers({...approvals,[id]:{reference:'fixture',status:'revoked'}}),[id]);
 assert.deepEqual(blockers(Object.create(approvals)),requiredReviews);
});
test('an explicit negative or malformed approval cannot be rescued by an old reference',()=>{
 const reviews=Object.fromEntries(requiredReviews.map(id=>[id,{reference:'fixture'}]));
 const media={assets:[{rights:'existing-commercial-approved'}]};
 const known=admittedCatalogue({...registry,manifests:[signed(m)]},['zipple'],now);
 for(const id of requiredReviews) for(const approved of [false,null,'false',0,{}]){
  const approvals={...reviews,[id]:{approved,reference:'fixture',status:'approved'}};
  assert.deepEqual(publicationBlockers({approvals},media,known,[{slug:'zipple'}]),[id]);
 }
});
