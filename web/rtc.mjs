export async function description(pc,offer){
 if(offer)await pc.setRemoteDescription({type:'offer',sdp:offer})
 await pc.setLocalDescription(offer?await pc.createAnswer():await pc.createOffer())
 if(pc.iceGatheringState!=='complete')await new Promise((resolve,reject)=>{
  const timeout=setTimeout(()=>reject(Error('ICE timeout')),10000)
  pc.onicegatheringstatechange=()=>{if(pc.iceGatheringState==='complete'){clearTimeout(timeout);resolve()}}
 })
 return pc.localDescription.sdp
}
export function guest(room,id,call,iceServers=[]){
 let pc,stream,ticket,busy=false,closed=false,muted=false
 function mute(value){
  muted=value!==false
  stream?.getAudioTracks().forEach(track=>{track.enabled=!muted})
 }
 function stop(){
  closed=true
  stream?.getTracks().forEach(t=>t.stop())
  stream=null
  pc?.close();pc=null
  const previous=ticket;ticket=null
  if(previous)call('signal',{p_room:room,p_guest:id,p_action:'leave',p_ticket:previous}).catch(()=>{})
 }
 async function start(video){
  if(pc||busy||closed)throw Error()
  busy=true
  try{
   stream=await navigator.mediaDevices.getUserMedia({audio:true,video})
   if(closed)throw Error()
   mute(muted)
   pc=new RTCPeerConnection({iceServers})
   for(const t of stream.getTracks())pc.addTrack(t,stream)
   const data=await description(pc)
   if(closed)throw Error()
   const base={p_room:room,p_guest:id}
   ticket=(await call('signal',{...base,p_action:'offer',p_data:data})).ticket
   if(!ticket||closed)throw Error()
   for(let i=0;i<25&&!closed;i++){
    await new Promise(r=>setTimeout(r,1200))
    if(closed)throw Error()
    const reply=await call('signal',{...base,p_action:'response'})
    if(reply?.ticket!==ticket||closed)throw Error()
    if(reply.sdp){await pc.setRemoteDescription({type:'answer',sdp:reply.sdp});return}
   }
   throw Error('timeout')
  }catch(e){stop();throw e}finally{busy=false}
 }
 return {start,stop,mute}
}
// Validate each live room as one snapshot. Never attach ambiguous seats or viewers.
export function studioGuests(room){
 if(room?.active!==true||!Array.isArray(room.guests))return []
 const rows=room.guests.filter(g=>g?.state==='live')
 if(rows.length>3||rows.some(g=>!Number.isInteger(g.seat)||g.seat<1||g.seat>3||
  typeof g.viewer!=='string'||!g.viewer.trim())||
  new Set(rows.map(g=>g.seat)).size!==rows.length||
  new Set(rows.map(g=>g.viewer)).size!==rows.length)return []
 return rows.filter(g=>g.confirmed===true&&g.invited!==false)
}
export function receivers(root,call,iceServers=[],relayOnly=false){
 const peers=new Map()
 let generation=0
 function remove(key){
  const p=peers.get(key)
  if(!p)return
  p.pc.close();p.view.srcObject?.getTracks().forEach(track=>track.stop());p.view.srcObject=null;p.view.remove();peers.delete(key)
 }
 function clear(){generation++;for(const key of peers.keys())remove(key)}
 async function sync(rooms){
  const stamp=++generation
  const live=rooms.flatMap(c=>rooms.filter(r=>r.id===c.id).length===1?studioGuests(c).map(g=>({...g,room:c.id,key:JSON.stringify([c.id,g.viewer])})):[])
  for(const key of peers.keys())if(!live.some(g=>g.key===key))remove(key)
  await Promise.all(live.map(async g=>{
   const {key}=g
   const old=peers.get(key)
   if(old){
    old.video=g.video===true
    old.view.muted=g.muted!==false
    for(const track of old.view.srcObject.getAudioTracks())track.enabled=!old.view.muted
    if(!g.video)for(const track of old.view.srcObject.getVideoTracks()){
     old.view.srcObject.removeTrack(track);track.stop()
    }
   }
   const base={p_room:g.room,p_guest:g.viewer}
   try{
    const offer=await call('signal',{...base,p_action:'read'})
    if(generation!==stamp)return
    if(!offer?.sdp||!offer.ticket){remove(key);return}
    if(old?.ticket===offer.ticket)return
    remove(key)
    const pc=new RTCPeerConnection({iceServers,iceTransportPolicy:relayOnly?'relay':'all'})
    const view=document.createElement('video')
    view.autoplay=true;view.playsInline=true;view.muted=g.muted!==false
    view.dataset.room=g.room;view.dataset.guest=g.viewer;view.width=280;view.setAttribute('aria-label','Place '+g.seat)
    const tracks=new MediaStream()
    view.srcObject=tracks
    root.append(view)
    const peer={pc,view,ticket:offer.ticket,video:g.video===true}
    peers.set(key,peer)
    pc.ontrack=({track})=>{
     if(peers.get(key)!==peer||(track.kind==='video'&&!peer.video)){track.stop();return}
     if(track.kind==='audio')track.enabled=!view.muted
     tracks.addTrack(track)
    }
    const data=await description(pc,offer.sdp)
    if(peers.get(key)?.pc!==pc||generation!==stamp){if(peers.get(key)?.pc===pc)remove(key);return}
    await call('signal',{...base,p_action:'answer',p_ticket:offer.ticket,p_data:data})
   }catch{if(generation===stamp)remove(key)}
  }))
 }
 return {sync,clear}
}