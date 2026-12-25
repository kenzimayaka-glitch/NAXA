import {studioGuests} from '../web/rtc.mjs'
// Only admitted WebRTC tracks of the selected room may enter the output.
export function createMixer(container,media,onOutput){
 const canvas=document.createElement('canvas')
 canvas.width=1280;canvas.height=720;canvas.style.maxWidth='100%'
 canvas.setAttribute('aria-label','Prévisualisation du programme')
 const ctx=canvas.getContext('2d')
 const monitor=document.createElement('div')
 const controls=document.createElement('div')
 const stop=document.createElement('button')
 stop.textContent='Couper la sortie'
 let finishOutput
 let room=null,lead=null,output=null,context=null,destination=null,timer
 const inputs=new Map()
 const permissions=new Map()
 function disconnect(id){
  const item=inputs.get(id)
  if(!item)return
  item.source.disconnect();item.gain.disconnect();inputs.delete(id)
 }
 function halt(){
  permissions.clear()
  const finish=finishOutput;finishOutput=null
  try{finish?.()}catch{console.warn('Transport shutdown failed')}
  clearInterval(timer)
  for(const key of inputs.keys())disconnect(key)
  output?.getTracks().forEach(t=>t.stop())
  output=null
  context?.close();context=null
  room=null;lead=null
  ctx.fillStyle='#111b35';ctx.fillRect(0,0,1280,720)
  controls.replaceChildren();monitor.hidden=true
 }
 function render(){
  const views=[...media.querySelectorAll('video')].filter(v=>v.dataset.room===room&&v.srcObject&&permissions.has(v.dataset.guest))
  views.sort((a,b)=>Number(b.dataset.guest===lead)-Number(a.dataset.guest===lead))
  const guests=views.slice(0,3)
  ctx.fillStyle='#111b35';ctx.fillRect(0,0,1280,720)
  const active=new Set()
  guests.forEach((view,index)=>{
   const id=view.dataset.guest
   const x=index===0?0:864,y=index===2?364:0
   const width=guests.length===1?1280:index===0?856:416
   const height=index===0?720:356
   ctx.fillStyle='#080c18';ctx.fillRect(x,y,width,height)
   if(permissions.get(id).video===true&&view.videoWidth&&view.readyState>=2){
    const scale=Math.min(width/view.videoWidth,height/view.videoHeight)
    const w=view.videoWidth*scale,h=view.videoHeight*scale
    ctx.drawImage(view,x+(width-w)/2,y+(height-h)/2,w,h)
   }
   ctx.font='bold 24px sans-serif';ctx.fillStyle='#f9d923'
   ctx.fillText('NAXA TV  ·  '+view.getAttribute('aria-label'),x+20,y+height-24)
   const track=view.srcObject.getAudioTracks().find(t=>t.readyState==='live')
   if(!track||view.muted||permissions.get(id).muted!==false){disconnect(id);return}
   active.add(id)
   if(inputs.get(id)?.track!==track){
    disconnect(id)
    const source=context.createMediaStreamSource(new MediaStream([track]))
    const gain=context.createGain()
    gain.gain.value=1/3
    source.connect(gain).connect(destination)
    inputs.set(id,{source,gain,track})
   }
  })
  for(const id of inputs.keys())if(!active.has(id))disconnect(id)
 }
 function select(id){
  halt()
  room=id
  context=new AudioContext()
  context.resume()
  destination=context.createMediaStreamDestination()
  monitor.hidden=false
  render()
  timer=setInterval(render,50)
  output=new MediaStream([...canvas.captureStream(20).getVideoTracks(),...destination.stream.getAudioTracks()])
  const finish=onOutput?.(room,output)
  if(typeof finish==="function")finishOutput=finish
 }
 function focus(id){lead=id;render()}
 function update(rooms){
  if(!room)return
  const current=rooms.find(r=>r.active&&r.id===room)
  if(!current){halt();return}
  const guests=studioGuests(current)
  permissions.clear()
  if(rooms.filter(c=>c.id===room).length!==1||guests.length!==current.guests.filter(g=>g.state==="live"&&g.confirmed===true).length){halt();return}
  for(const g of guests)permissions.set(String(g.viewer),{video:g.video,muted:g.muted})
  controls.replaceChildren()
  for(const g of guests){
   const b=document.createElement('button')
   b.textContent='Cadre principal · '+g.seat
   b.onclick=()=>focus(g.viewer)
   controls.append(b)
  }
  render()
 }
 stop.onclick=halt
 monitor.append(stop,controls,canvas)
 monitor.hidden=true
 container.append(monitor)
 return {halt,select,update}
}