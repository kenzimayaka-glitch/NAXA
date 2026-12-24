import {chromium} from 'playwright'
import assert from 'node:assert/strict'
const browser=await chromium.launch({args:['--autoplay-policy=no-user-gesture-required']})
try{
 const page=await browser.newPage()
 await page.goto('http://localhost:8112/web/')
 const result=await page.evaluate(async()=>{
  const {description,receivers}=await import('/web/rtc.mjs')
  const pc=new RTCPeerConnection()
  const canvas=document.createElement('canvas')
  const ctx=canvas.getContext('2d')
  const stream=canvas.captureStream(10)
  const timer=setInterval(()=>{ctx.fillStyle='gold';ctx.fillRect(0,0,300,150)},80)
  pc.addTrack(stream.getVideoTracks()[0],stream)
  const sdp=await description(pc)
  const root=document.createElement('section')
  document.body.append(root)
  const receiver=receivers(root,async(_,data)=>{
   if(data.p_action==='read')return {sdp,ticket:'ticket'}
   await pc.setRemoteDescription({type:'answer',sdp:data.p_data})
  })
  const g={state:'live',viewer:'1',video:true,confirmed:true,seat:1,muted:false}
  const rooms=[{active:true,id:'A',guests:[g]}]
  await receiver.sync(rooms)
  const video=root.querySelector('video')
  for(let i=0;i<100&&!video.videoWidth;i++)await new Promise(r=>setTimeout(r,100))
  const width=video.videoWidth
  g.muted=true;await receiver.sync(rooms)
  const muted=video.muted
  await receiver.sync([])
  clearInterval(timer);pc.close();stream.getTracks().forEach(t=>t.stop())
  return [width,muted,root.children.length]
 })
 assert.deepEqual(result,[300,true,0])
}finally{await browser.close()}