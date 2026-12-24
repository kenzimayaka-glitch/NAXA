import test from 'node:test';import assert from 'node:assert/strict';import {parseSession} from '../../../apps/web/loyable/src/session.mjs';
const fixture={app_code:"loyable",device_id:"d",expires_in:3600,require_password_change:false,account:{member_id:"m",organization_id:"o",role_code:"owner",active_site_ids:[],accepted_legal_documents:[],legal_test_available:true,legal_test_acknowledged:true}};
test("test access remains distinct from legal acceptance, and is owner-only",()=>{const s=parseSession(fixture);assert.equal(s.legalAccepted,false);assert.equal(s.legalTestAcknowledged,true);assert.equal(parseSession({...fixture,account:{...fixture.account,role_code:"tenant"}}).legalTestAcknowledged,false);assert.equal(parseSession({...fixture,account:{...fixture.account,legal_test_available:false}}).legalTestAcknowledged,false);});

test("trial acknowledgement requires two explicit booleans and cannot accept terms",()=>{
 for (const bad of [undefined,null,0,1,"true","false",false]) {
  for (const key of ["legal_test_available","legal_test_acknowledged"]) {
   const session=parseSession({...fixture,account:{...fixture.account,[key]:bad}});
   assert.equal(session.legalTestAcknowledged,false);
   assert.equal(session.legalAccepted,false);
  }
 }
});
