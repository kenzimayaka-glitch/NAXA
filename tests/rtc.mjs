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

 const client=await browser.newPage({serviceWorkers:'block'})
 await client.route('**/web/config.mjs',r=>r.fulfill({contentType:'text/javascript',body:"export const endpoint='https://mock.invalid',key='test'"}))
 await client.goto('http://localhost:8112/web/')
 await client.evaluate(async()=>{
  const {participate}=await import('/web/guest.mjs')
  const root=document.createElement('section')
  root.id='guest-test';document.body.append(root)
  const original=window.fetch
  const context=new AudioContext()
  const canvas=document.createElement('canvas')
  window.stage={state:'live',invited:true,confirmed:true,video:true,muted:false}
  window.takes=[]
  window.signals=[]
  window.fetch=async(url,opts)=>{
   if(!String(url).startsWith('https://mock.invalid/'))return original(url,opts)
   if(url.endsWith('tv_signal')){
    const {p_action}=JSON.parse(opts.body)
    signals.push(p_action)
    return Response.json({ticket:'test'})
   }
   if(opts.method==='DELETE'){window.stage=null;return new Response(null,{status:204})}
   return Response.json(window.stage?[window.stage]:[])
  }
  navigator.mediaDevices.getUserMedia=async({video})=>{
   const stream=context.createMediaStreamDestination().stream
   if(video)stream.addTrack(canvas.captureStream().getVideoTracks()[0])
   takes.push(stream)
   if(window.deferMedia)await new Promise(resolve=>{window.grant=resolve})
   return stream
  }
  window.detachGuest=participate(root,'room',{access_token:'mock',user:{id:'viewer'}},0)
 })
 const area=client.locator('#guest-test')
 const click=label=>area.getByRole('button',{name:label,exact:true}).click({timeout:8000})
 const refresh=()=>client.evaluate(()=>window.dispatchEvent(new Event('pageshow')))
 await click('Activer micro et caméra')
 await client.waitForFunction(()=>signals.includes('offer'))
 await click('Couper mon micro')
 assert.deepEqual(await client.evaluate(()=>takes[0].getTracks().map(t=>[t.kind,t.enabled]).sort()),[['audio',false],['video',true]])
 await click('Réactiver le micro')
 await area.getByRole('button',{name:'Couper mon micro'}).waitFor({timeout:8000})
 assert.equal(await client.evaluate(()=>takes[0].getAudioTracks()[0].enabled),true)
 await client.evaluate(()=>{window.stage.muted=true})
 await refresh()
 await client.waitForFunction(()=>document.getElementById('guest-test').textContent.includes('Micro coupé en régie'),null,{timeout:8000})
 assert.equal(await client.evaluate(()=>takes[0].getAudioTracks()[0].enabled),false)
 await client.evaluate(()=>{window.stage.muted=false})
 await refresh()
 await area.getByRole('button',{name:'Réactiver le micro'}).waitFor({timeout:8000})
 assert.equal(await client.evaluate(()=>takes[0].getAudioTracks()[0].enabled),false)
 await client.evaluate(()=>{window.stage.confirmed=false})
 await refresh()
 await client.waitForFunction(()=>takes[0].getTracks().every(t=>t.readyState==='ended'))
 assert.equal(await area.getByRole('button',{name:/Activer/}).count(),0)
 assert.equal(await client.evaluate(()=>signals.filter(s=>s==='leave').length),1)
 await client.evaluate(()=>{window.stage.confirmed=true;window.stage.video=false;window.deferMedia=true})
 await refresh()
 await click('Activer le micro')
 await client.waitForFunction(()=>!!window.grant)
 await click('Quitter')
 await client.evaluate(()=>grant())
 await client.waitForFunction(()=>takes[1].getTracks().every(t=>t.readyState==='ended'))
 assert.deepEqual(await client.evaluate(()=>[takes.length,takes[1].getVideoTracks().length,signals.filter(s=>s==='offer').length]),[2,0,1])
 // If consent changes during the browser prompt, do not publish another SDP.
 await client.evaluate(()=>{
  window.grant=null
  window.stage={state:'live',invited:true,confirmed:true,video:true,muted:false}
 })
 await refresh()
 await click('Activer micro et caméra')
 await client.waitForFunction(()=>!!window.grant)
 await client.evaluate(()=>{window.stage.video=false;grant()})
 await client.waitForFunction(()=>takes[2].getTracks().every(t=>t.readyState==='ended'),null,{timeout:12000})
 assert.equal(await client.evaluate(()=>signals.filter(s=>s==='offer').length),1)
 await client.evaluate(()=>{window.deferMedia=false})
 await click('Activer le micro')
 await client.waitForFunction(()=>signals.filter(s=>s==='offer').length===2)
 await client.evaluate(()=>window.dispatchEvent(new Event('pagehide')))
 assert.equal(await client.evaluate(()=>takes[3].getTracks().every(t=>t.readyState==='ended')),true)
 await client.evaluate(()=>detachGuest())
 await client.close()
}finally{await browser.close()}