import test from 'node:test'
import assert from 'node:assert/strict'
import {request,reviewRpc} from './security-api.ts'
const id=n=>String(n).padStart(8,'0')+'-0000-0000-0000-000000000001'
const organization=id(1),site=id(2),userId=id(3)
const session={userId,expiresAt:Date.now()+60000,accessToken:'fake',publicKey:'sb_publishable_fixture',sites:[
 {id:site,organization_id:organization},{id:id(4),organization_id:id(5)}
]}
const query={p_org:organization,p_start:'2026-12-24T00:00:00Z',p_end:'2026-12-25T00:00:00Z'}
const row={organization_id:organization,site_id:site}
const report=sites=>async()=>Response.json({organization_id:organization,sites})
test('only scoped single-site and company reports',async()=>{
 const result=await reviewRpc(session,'sec_org_report',query,report([row]))
 assert.deepEqual(result.sites,[row])
 for(const sites of [[row,row],[{...row,site_id:id(4)}],[{...row,organization_id:id(5)}]]){
  await assert.rejects(reviewRpc(session,'sec_org_report',query,report(sites)),/REPORT_SCOPE/)
 }
})
test('no requests after revocation or cross-site selection',async()=>{
 let calls=0
 const transport=async()=>{calls++;return Response.json([])}
 await assert.rejects(request({...session,expiresAt:1},'sec_alarm_events',{site,organization},transport))
 await assert.rejects(request(session,'sec_shifts',{site:id(4),organization},transport))
 await assert.rejects(request(session,'sec_alarm_events',{site,organization,method:'POST'},transport))
 await assert.rejects(reviewRpc(session,'sec_alarm_action',{p_site:site,p_org:organization,p_op:'disable'},transport))
 assert.equal(calls,0)
})
test('withdrawal while report is pending discards stale result',async()=>{
 const scope={...session}
 await assert.rejects(reviewRpc(scope,'sec_site_report',{...query,p_site:site},async()=>{
  scope.sites=[]
  return Response.json(row)
 }),/MEMBERSHIP_REQUIRED/)
})
test('alarm readback requires a single matching organization and reference',async()=>{
 const alarm=id(7)
 await assert.rejects(request(session,'sec_alarm_events',{site,organization,id:alarm},async url=>{
  assert.equal(url.searchParams.get('id'),'eq.'+alarm)
  return Response.json([{...row,id:id(8)}])
 }),/READ_SCOPE/)
})
