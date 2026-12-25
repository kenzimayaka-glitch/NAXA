import test from 'node:test'
import assert from 'node:assert/strict'
import {createPreviewTransport,loadCockpit} from '../../integration/FAMILLE-NAXA/apps/naxa360/bi/cockpit-model.mjs'
const asOf='2026-12-25T08:05:00.000Z'
const catalog=()=>['A','B'].map(subjectId=>({id:subjectId,label:subjectId,type:'target',scope:{unitId:subjectId},subjectId}))
const response=subjectId=>Response.json({status:'PREVIEW',policyId:'p',policyVersion:2,
 calculation:{status:'OK',achievementBps:subjectId==='A'?'2500':'7000',met:false,remaining:10}})
test('last response after reassignment also clears the first KPI',async()=>{
 let token='first',late=true
 const preview=createPreviewTransport({tenantId:'org',getToken:()=>token,fetcher:async(_,opts)=>{
  const {subjectId}=JSON.parse(opts.body)
  if(subjectId==='B'&&late){await new Promise(r=>setImmediate(r));token='other'}
  return response(subjectId)
 }})
 const stale=await loadCockpit({catalog:catalog(),asOf,preview})
 assert(stale.rows.every(r=>r.status==='FORBIDDEN'&&!('value' in r)))
 late=false
 const fresh=await loadCockpit({catalog:catalog(),asOf,preview})
 assert.deepEqual(fresh.rows.map(r=>r.value.achievementBps),['2500','7000'])
})
test('a changed catalogue cannot reassign a pending result and a failed peer stays unavailable',async()=>{
 const selection=catalog()
 const result=loadCockpit({asOf,catalog:selection,preview:async q=>{
  if(q.subjectId==='B')throw Error('offline')
  return {code:200,body:await response(q.subjectId).json()}
 }})
 selection[0].scope.unitId='elsewhere';selection[0].label='other'
 const {rows}=await result
 assert.deepEqual([rows[0].label,rows[0].scope.unitId,rows[0].value.achievementBps,rows[1].status],['A','A','2500','SERVICE_UNAVAILABLE'])
})
