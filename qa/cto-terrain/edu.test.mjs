import test from 'node:test'
import assert from 'node:assert/strict'
import {createWideMeetStatus} from '../../integration/FAMILLE-NAXA/apps/web/campus237/server/widemeet-p03.mjs'
const id='00000000-0000-4000-8000-000000000001'
const fixture=()=>({
 meeting:{id:'session',schoolId:'north',organizerId:'teacher',mode:'video',state:'confirmed',start:50,end:200},
 actor:{id:'learner'},invitation:{schoolId:'north',meetingId:'session',actorId:'learner',status:'accepted',identityVerified:true,expiresAt:150},
 provider:{appId:'widemeet',schoolId:'north',status:'approved',contractVerified:true,privacyVerified:true,roomRef:id,meetingId:'session',expiresAt:160}
})
function adapter(change=()=>{},before=()=>{}){
 const cred={actorId:'learner',schoolId:'north',roomRef:id,memberId:id,token:'a'.repeat(64),expiresAt:140}
 let calls=0,lookups=0
 const handle=createWideMeetStatus({endpoint:'https://fixture.invalid/functions/v1/widemeet-room/read',clock:()=>100,
  resolveCredential:async()=>{before(++lookups);return cred},
  fetchImpl:async()=>{calls++;change(cred);return Response.json({id,lobbyRequired:true,recording:'off',response:'accepted',status:'open',members:['private']})}})
 return {handle,calls:()=>calls}
}
test('a withdrawn invitation stops the room query even if the credential loaded successfully',async()=>{
 const input=fixture();const app=adapter(undefined,()=>{input.invitation.revokedAt=99})
 assert.equal((await app.handle(input)).status,'denied');assert.equal(app.calls(),0)
})
test('withdrawal while waiting, reassignment, network interruption and safe resumption',async()=>{
 for(const change of [x=>x.invitation.status='revoked',x=>x.provider.privacyVerified=false,x=>x.meeting.state='cancelled',(_,c)=>c.memberId=id.slice(0,-1)+'2',()=>{throw Error('offline')}]){
  const input=fixture(),app=adapter(cred=>change(input,cred))
  const r=await app.handle(input);assert.equal(r.status,'denied');assert(!('roomRef' in r))
 }
 const result=await adapter().handle(fixture())
 assert.deepEqual(result,{status:'provider_room_verified',meetingId:'session',roomRef:id,hostAdmissionRequired:true,tokenIssued:false,recordingAllowed:false})
})
