import {chromium} from 'playwright'
import assert from 'node:assert/strict'
const browser=await chromium.launch({args:['--autoplay-policy=no-user-gesture-required']})
try{
 const page=await browser.newPage()
 await page.goto('http://localhost:8112/web/')
 const state=await page.evaluate(async()=>{
  const {createMixer}=await import('/my-naxa/mixer.mjs')
  const media=document.createElement('div'),root=document.createElement('div')
  document.body.replaceChildren(root,media)
  let stream
  const guests=[]
  for(let i=0;i<4;i++){
   const canvas=document.createElement('canvas')
   canvas.width=320;canvas.height=180
   const video=document.createElement('video')
   video.muted=true
   video.dataset.room=i===0?'other':'studio'
   video.dataset.guest=String(i)
   video.srcObject=canvas.captureStream(5)
   const ctx=canvas.getContext('2d')
   ctx.fillStyle=['white','red','green','blue'][i];ctx.fillRect(0,0,320,180)
   media.append(video)
   await video.play()
   if(i)guests.push({viewer:String(i),seat:i,state:'live',confirmed:true,video:true,muted:false})
  }
  const mixer=createMixer(root,media,(id,s)=>{stream=s})
  mixer.select('studio')
  mixer.update([{id:'studio',active:true,guests}])
  const ctx=root.querySelector('canvas').getContext('2d')
  const pixel=()=>Array.from(ctx.getImageData(400,360,1,1).data)
  const a=pixel()
  root.querySelectorAll('button')[3].click()
  const b=pixel()
  const count=stream.getVideoTracks().length
  guests[2].video=false
  mixer.update([{id:'studio',active:true,guests}])
  const hidden=pixel()
  guests[2].confirmed=false
  mixer.update([{id:'studio',active:true,guests}])
  const next=pixel()
  if(hidden[2]>60||next[0]<180||media.querySelectorAll('video').length!==4)throw Error('stale camera')
  mixer.update([])
  return [a[0]>180&&a[2]<70,b[2]>180&&b[0]<70,count,stream.getTracks().every(t=>t.readyState==='ended')]
 })
 assert.deepEqual(state,[true,true,1,true])
}finally{await browser.close()}