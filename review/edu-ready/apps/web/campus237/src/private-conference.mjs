import {conferenceClock} from './conference-window.mjs';
// Call only after an explicit join gesture and media consent. No automatic reconnect.
// Production clients must use school-approved TURN with short-lived credentials.
export async function joinConference({stream,mentor,signal,remoteVideo,turn,onClose}){
 const loopback=['localhost','127.0.0.1','[::1]'].includes(location.hostname);
 const local=loopback&&!turn;
 const lease=conferenceClock();
 let pc,closed=false,timer,deadline;
 const stop=()=>{
  if(closed)return;
  closed=true;
  clearTimeout(timer);clearTimeout(deadline);
  window.removeEventListener('pagehide',stop);
  window.removeEventListener('offline',stop);
  stream.getTracks().forEach(track=>track.stop());
  pc?.close();remoteVideo.srcObject=null;
  Promise.resolve().then(()=>signal('close')).catch(()=>{});
  onClose?.();
 };
 const heartbeat=ms=>{
  clearTimeout(deadline);
  deadline=setTimeout(stop,ms);
 };
 const authorisedPoll=async()=>{
  const sent=lease.begin();
  const info=await signal('poll');
  if(closed)throw Error();
  heartbeat(lease.confirm(info,sent));
  return info;
 };
 try{
  if(!loopback&&location.protocol!=='https:')throw Error();
  if(!local&&(!turn||typeof turn.urls!=='string'||!/^turns:[A-Za-z0-9.-]+(?::[0-9]{1,5})?(?:\?transport=tcp)?$/.test(turn.urls)||!turn.username||!turn.credential))throw Error();
  pc=new RTCPeerConnection({iceServers:local?[]:[turn],iceTransportPolicy:local?'all':'relay'});
  window.addEventListener('pagehide',stop);window.addEventListener('offline',stop);
  pc.onconnectionstatechange=()=>{
   if(pc.connectionState==='connected'&&!closed)signal('connected').catch(stop);
   if(['failed','disconnected','closed'].includes(pc.connectionState))stop();
  };
  pc.ontrack=e=>{
   if(closed)return;
   try{lease.current();remoteVideo.srcObject=e.streams[0]}catch{stop()}
  };
  for(const track of stream.getTracks()){
   pc.addTrack(track,stream);
   track.addEventListener('ended',stop,{once:true});
  }
  async function publish(description){
   await pc.setLocalDescription(description);
   if(pc.iceGatheringState!=='complete')await new Promise((resolve,reject)=>{
    const t=setTimeout(()=>reject(Error()),5000);
    pc.onicegatheringstatechange=()=>{if(pc.iceGatheringState==='complete'){clearTimeout(t);resolve()}};
   });
   if(closed)throw Error();
   lease.current();
   await signal(description.type,pc.localDescription.sdp);
  }
  async function poll(){
   if(closed)return;
   try{
    const info=await authorisedPoll();
    if(info.remote&&!pc.remoteDescription){
     await pc.setRemoteDescription({type:mentor?'answer':'offer',sdp:info.remote});
     if(!mentor)await publish(await pc.createAnswer());
    }
    if(!closed)timer=setTimeout(poll,pc.remoteDescription?1500:400);
   }catch{stop()}
  }
  heartbeat(8000);
  await authorisedPoll();
  if(mentor)await publish(await pc.createOffer());
  await poll();
  if(closed)throw Error();
  return {stop,stats:()=>pc.getStats(),
    media:(kind,enabled)=>{
     if(closed||!['audio','video'].includes(kind)||typeof enabled!=='boolean')throw Error('ROOM_UNAVAILABLE');
     try{lease.current()}catch(e){stop();throw e}
     for(const t of stream.getTracks().filter(t=>t.kind===kind))t.enabled=enabled;
    },
    hand:async up=>{if(closed||typeof up!=='boolean')throw Error('ROOM_UNAVAILABLE');try{lease.current();const ack=await signal(up?'raise':'lower');lease.current();return ack.hand}catch(e){stop();throw e}}
  };
 }catch{stop();throw Error('ROOM_UNAVAILABLE')}
}
