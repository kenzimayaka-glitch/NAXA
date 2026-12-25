import test from 'node:test'
import assert from 'node:assert/strict'
import {reviewRpc} from './security-api.ts'
test('no physical or stale operation accepted as an internal escalation',async()=>{
 const id=n=>String(n).padStart(8,'0')+'-0000-0000-0000-000000000001'
 const body={p_org:id(1),p_site:id(2),p_event:id(3),p_alarm:id(4),p_op:'escalate',p_reason:'test'}
 const session={accessToken:'test',publicKey:'sb_publishable_test',expiresAt:Date.now()+60000,userId:id(5),sites:[{id:id(2),organization_id:id(1)}]}
 const valid={organization_id:id(1),site_id:id(2),event_id:id(3),alarm_id:id(4),actor_id:id(5),operation:'escalate',physical_action:false}
 for(const mismatch of [{event_id:id(6)},{alarm_id:id(6)},{actor_id:id(6)},{physical_action:true},{operation:'ack'}]){
  await assert.rejects(reviewRpc(session,'sec_alarm_action',body,async()=>Response.json({...valid,...mismatch})),/ALARM_RECEIPT/)
 }
 assert.deepEqual(await reviewRpc(session,'sec_alarm_action',body,async()=>Response.json(valid)),valid)
})
