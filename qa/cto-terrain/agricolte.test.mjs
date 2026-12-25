import {test} from 'node:test'
import assert from 'node:assert/strict'
import {canonicalApply,canonicalSeed} from '../../integration/FAMILLE-NAXA/apps/web/kultiva/canonical-core.mjs'
import {createSessionController} from '../../integration/FAMILLE-NAXA/apps/web/kultiva/session-controller.mjs'
const id=n=>'00000000-0000-4000-8000-'+String(n).padStart(12,'0')
const scope={organizationId:id(1),siteId:id(2)}
for(const failure of ['role','journal','network'])test('review resumes at the recorded event after '+failure,async()=>{
 const seed=()=>canonicalSeed(scope.siteId,'North')
 const commands=[3,4].map(i=>({id:id(i),entityId:id(i),farmId:scope.siteId,kind:'plot.create',expectedVersion:0,payload:{name:'plot-'+i,areaM2:100}}))
 const local=commands.reduce((state,c)=>canonicalApply(state,scope.siteId,c).state,seed())
 let remote=seed(),version=1,active=true,checkpoint=null,recovered=0,closes=0
 const receipts=new Map(),sent=[]
 const fetcher=async(url,options)=>{
  const body=JSON.parse(options.body)
  assert.equal(body.siteId,scope.siteId)
  if(url.endsWith('/session'))return Response.json({...scope,actorId:id(5),role:'administrator',roleVersion:version,active:true})
  if(url.endsWith('/read'))return Response.json({...scope,revision:remote.outbox.length,snapshot:remote})
  if(url.endsWith('/receipt')){recovered++;return Response.json(receipts.get(body.eventId))}
  assert(url.endsWith('/push'));assert.equal(body.revision,remote.outbox.length)
  const {command}=body
  const next=canonicalApply(remote,scope.siteId,command)
  assert(next.ok&&!next.duplicate)
  remote=next.state;sent.push(command.id)
  const receipt={...scope,eventId:command.id,revision:remote.outbox.length,state:'acknowledged',paymentVerified:false,externalDeliveryVerified:false}
  receipts.set(command.id,receipt)
  if(active){
   if(failure==='role')version++
   if(failure==='journal')local.outbox[1].command.payload.areaM2=999
   if(failure==='network')throw Error('RESPONSE_LOST')
  }
  return Response.json(receipt)
 }
 const controller=createSessionController({scope,base:'http://127.0.0.1:17335',getToken:async()=>'fixture',fetcher,
  openStore:async()=>({load:async()=>checkpoint,save:async(g,s)=>{assert.equal(g,checkpoint?.generation??0);checkpoint=s;return true},close:()=>closes++})})
 assert.equal((await controller.preview(local)).pending,2)
 await assert.rejects(controller.confirm(local),failure==='role'?/IDENTITY_CHANGED/:failure==='journal'?/LOCAL_JOURNAL_CHANGED/:/RESPONSE_LOST/)
 assert.deepEqual(sent,[id(3)])
 await assert.rejects(controller.confirm(local),/REVIEW_REQUIRED/)
 active=false;local.outbox[1].command.payload.areaM2=100
 assert.equal((await controller.preview(local)).pending,1)
 const result=await controller.confirm(local)
 assert.equal(result.state,'confirmed');assert.equal(result.confirmed,2)
 assert.deepEqual(sent,[id(3),id(4)]);assert.equal(recovered,1);assert.equal(closes,2)
 assert.equal(checkpoint.receipts.length,2);assert.deepEqual(remote.outbox.map(x=>x.id),sent)
})
