import {guest} from './rtc.mjs'
import {endpoint,key} from './config.mjs'
export function participate(root,room,auth,lang){
 let stopped=false,peer,pending=false
 const headers={apikey:key,Authorization:'Bearer '+auth.access_token,'Content-Type':'application/json'}
 const t=(...words)=>words[lang]
 async function api(path,method='GET',body){
  const res=await fetch(endpoint+'/rest/v1/'+path,{headers,method,cache:'no-store',body:JSON.stringify(body)})
  if(!res.ok)throw Error()
  const text=await res.text()
  return text?JSON.parse(text):null
 }
 const rpc=(name,data)=>api('rpc/tv_'+name,'POST',data)
 const path='tv_stage?room=eq.'+encodeURIComponent(room)
 function button(label,action){
  const b=document.createElement('button');b.textContent=label
  b.onclick=async()=>{
   if(pending||stopped)return
   pending=true
   try{await action()}catch{peer?.stop();peer=null;root.textContent=t('Échec','Failed','فشل')}
   finally{pending=false;refresh()}
  }
  root.append(b)
 }
 async function refresh(){
  if(stopped||pending)return
  try{
   const [g]=await api(path+'&select=invited,confirmed,state,video,muted')
   if(stopped||pending)return
   root.replaceChildren()
   if(g?.state!=='live'){peer?.stop();peer=null}
   if(!g){button(t('Demander la parole','Request to speak','طلب التحدث'),()=>api('tv_stage','POST',{room}));return}
   if(g.invited&&!g.confirmed){
    button(t('Accepter en audio','Accept audio','قبول صوتي'),()=>rpc('confirm',{p_room:room,p_video:false}))
    button(t('Accepter en vidéo','Accept video','قبول فيديو'),()=>rpc('confirm',{p_room:room,p_video:true}))
   }else if(g.state==='live'){
    if(!peer)button(g.video?t('Activer micro et caméra','Start mic and camera','تفعيل الميكروفون والكاميرا'):t('Activer le micro','Start microphone','تفعيل الميكروفون'),async()=>{
     peer=guest(room,auth.user.id,rpc)
     root.replaceChildren();buttonLeave()
     pending=false
     await peer.start(g.video)
    })
    else root.textContent=t('Liaison régie','Studio link','اتصال الاستوديو')
   }else root.textContent=t('En attente','Waiting','انتظار')
   buttonLeave()
  }catch{peer?.stop();peer=null;if(!stopped)root.textContent=t('Régie indisponible','Studio unavailable','الاستوديو غير متاح')}
 }
 function buttonLeave(){button(t('Quitter','Leave','خروج'),()=>{peer?.stop();peer=null;return api(path,'DELETE')})}
 const timer=setInterval(refresh,2500)
 const halt=()=>{peer?.stop();peer=null}
 window.addEventListener('pagehide',halt)
 refresh()
 return ()=>{stopped=true;window.removeEventListener("pagehide",halt);clearInterval(timer);peer?.stop();root.replaceChildren()}
}