import assert from 'node:assert/strict'
import test from 'node:test'
import {request,reviewRpc} from '../../integration/FAMILLE-NAXA/apps/web/naxa-security/src/security-api.ts'
const id=n=>'00000000-0000-4000-8000-'+String(n).padStart(12,'0')
const org=id(1),site=id(2),userId=id(3)
const session=()=>({userId,publicKey:'sb_publishable_fixture',accessToken:'fixture',expiresAt:Date.now()+30000,sites:[{organization_id:org,id:site}]})
const field={p_org:org,p_site:site,p_event:id(4),p_target:id(5),p_operation:'patrol_check',p_detail:{index:1,reason:'fixture'}}
const row={organization_id:org,site_id:site,actor_id:userId,event_id:field.p_event,target_id:field.p_target,operation:'patrol_check'}
test('patrol and passage reads refuse a mixed site or an expired session',async()=>{
 for(const resource of ['sec_patrols','sec_patrol_checks','sec_passage_logs']){
  const options={organization:org,site}
  let sends=0
  await assert.rejects(request(session(),resource,{...options,site:id(6)},async()=>{sends++}),/MEMBERSHIP_REQUIRED/)
  assert.equal(sends,0)
  await assert.rejects(request(session(),resource,options,async()=>Response.json([row,{...row,site_id:id(6)}])),/READ_SCOPE/)
  const active=session()
  await assert.rejects(request(active,resource,options,async()=>{active.expiresAt=1;return Response.json([row])}),/MEMBERSHIP_REQUIRED/)
  assert.deepEqual(await request(session(),resource,options,async()=>Response.json([row])),[row])
 }
})
test('one recorded checkpoint after a lost response, revoked site and late receipt rejected',async()=>{
 const journal=new Map()
 const send=(active,transport)=>reviewRpc(active,'sec_field_action',field,transport)
 const store=(_,opts)=>{const key=JSON.parse(opts.body).p_event;journal.set(key,row);return Response.json(journal.get(key))}
 await assert.rejects(send(session(),async(...args)=>{store(...args);throw Error('offline')}),/offline/)
 assert.deepEqual(await send(session(),store),row);assert.equal(journal.size,1)
 const active=session()
 await assert.rejects(send(active,async()=>{active.sites=[];return Response.json(row)}),/MEMBERSHIP_REQUIRED/)
 for(const edit of [{target_id:id(9)},{event_id:id(9)},{site_id:id(9)},{actor_id:id(9)},{operation:'patrol_review'}]){
  await assert.rejects(send(session(),async()=>Response.json({...row,...edit})),/PATROL_RECEIPT/)
 }
})
