import test from 'node:test'
import assert from 'node:assert/strict'
import {request} from '../src/security-api.ts'
const site=crypto.randomUUID(), organization=crypto.randomUUID(), record=crypto.randomUUID()
const session={userId:crypto.randomUUID(),accessToken:'fixture',publicKey:'sb_publishable_fixture',sites:[{id:site,organization_id:organization}],expiresAt:Date.now()+60000}
const options={site,organization,record}
const row={id:record,organization_id:organization,site_id:site}
test('record and id agree, no transport on conflicting references',async()=>{
 let sent=0
 const send=async url=>{
  sent++
  assert.equal(url.searchParams.get('id'),'eq.'+record)
  assert.equal(url.searchParams.get('site_id'),'eq.'+site)
  return Response.json([row])
 }
 for(const query of [options,{...options,id:record}])assert.deepEqual(await request(session,'sec_alarm_events',query,send),[row])
 await assert.rejects(request(session,'sec_alarm_events',{...options,id:crypto.randomUUID()},send),/INVALID_REFERENCE/)
 assert.equal(sent,2)
})
test('ambiguous receipt and membership withdrawn while reading',async()=>{
 await assert.rejects(request(session,'sec_alarm_events',options,async()=>Response.json([row,row])),/READ_SCOPE/)
 const changed={...session}
 await assert.rejects(request(changed,'sec_shifts',options,async()=>{changed.sites=[];return Response.json([row])}),/MEMBERSHIP_REQUIRED/)
})
