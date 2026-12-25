import {chromium} from 'playwright'
import assert from 'node:assert/strict'
const browser=await chromium.launch({args:['--autoplay-policy=no-user-gesture-required']})
try{
 const page=await browser.newPage()
 await page.goto('http://127.0.0.1:8112/web/')
 const result=await page.evaluate(async iceServers=>{
  const {description,receivers}=await import('/web/rtc.mjs')
  const peers=await Promise.all([1,2,3].map(async seat=>{
   const pc=new RTCPeerConnection({iceServers,iceTransportPolicy:'relay'})
   const canvas=document.createElement('canvas')
   canvas.width=160*seat
   const ctx=canvas.getContext('2d')
   const stream=canvas.captureStream(12)
   const timer=setInterval(()=>{ctx.fillStyle=['red','green','blue'][seat-1];ctx.fillRect(0,0,canvas.width,150)},80)
   pc.addTrack(stream.getVideoTracks()[0],stream)
   // Negotiate audio without recording or generating any audio samples.
   pc.addTransceiver('audio',{direction:'sendonly'})
   const sdp=await description(pc)
   if(!sdp.includes('typ relay'))throw Error('Missing TURN candidate')
   return {pc,sdp,timer,stream,guest:{seat,viewer:String(seat),state:'live',confirmed:true,video:true,muted:false}}
  }))
  const root=document.createElement('div')
  document.body.append(root)
  const rx=receivers(root,async(_,args)=>{
   const p=peers[Number(args.p_guest)-1]
   if(args.p_action==='read')return {sdp:p.sdp,ticket:args.p_guest}
   await p.pc.setRemoteDescription({type:'answer',sdp:args.p_data})
  },iceServers,true)
  const room={id:'test',active:true,guests:peers.map(p=>p.guest)}
  await rx.sync([room])
  for(let n=0;n<150&&[...root.children].filter(v=>v.videoWidth).length<3;n++)await new Promise(r=>setTimeout(r,100))
  const widths=[...root.children].map(v=>v.videoWidth).sort((a,b)=>a-b)
  const paths=await Promise.all(peers.map(async({pc})=>{
   const stats=await pc.getStats()
   const pair=[...stats.values()].find(v=>v.type==='candidate-pair'&&v.nominated&&v.state==='succeeded')
   if(!pair)return []
   return [stats.get(pair.localCandidateId).candidateType,stats.get(pair.remoteCandidateId).candidateType]
  }))
  const tracks=[1,2,3].map(id=>root.querySelector('[data-guest="'+id+'"]').srcObject.getAudioTracks()[0])
  if(!tracks.every(t=>t?.enabled&&t.readyState==='live'))throw Error('Three audio receivers expected')
  room.guests[1].muted=true
  await rx.sync([room])
  if(!tracks[0].enabled||tracks[1].enabled||!tracks[2].enabled)throw Error('Mute isolation')
  room.guests[1].muted=false
  room.guests.pop()
  await rx.sync([room])
  if(!tracks[1].enabled||tracks[2].readyState!=='ended')throw Error('Resume or remove')
  const remaining=[...root.children].map(v=>v.dataset.guest).sort()
  room.guests[0].video=false
  await rx.sync([room])
  const count=root.querySelector('[data-guest="1"]').srcObject.getVideoTracks().length
  rx.clear()
  if(tracks.some(t=>t.readyState!=='ended'))throw Error('Audio cleanup')
  for(const p of peers){clearInterval(p.timer);p.pc.close();p.stream.getTracks().forEach(t=>t.stop())}
  return {widths,paths,remaining,count,end:root.children.length}
 },[{urls:'turn:'+process.env.RELAY_HOST+':3489?transport=udp',username:'runner',credential:process.env.RELAY_PASS}])
 assert.deepEqual(result,{widths:[160,320,480],paths:Array(3).fill(['relay','relay']),remaining:['1','2'],count:0,end:0})
}finally{await browser.close()}