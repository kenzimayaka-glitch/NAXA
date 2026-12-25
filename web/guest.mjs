import {guest} from './rtc.mjs'
import {endpoint,key} from './config.mjs'

export function participate(root,room,auth,lang){
 let stopped=false,pending=false,checking=false,generation=0,peer,mode,paused=false,linked=false
 const headers={apikey:key,Authorization:'Bearer '+auth.access_token,'Content-Type':'application/json'}
 const t=(...words)=>words[lang]
 async function api(path,method='GET',body){
  const controller=new AbortController()
  const timer=setTimeout(()=>controller.abort(),6000)
  try{
   const res=await fetch(endpoint+'/rest/v1/'+path,{headers,method,cache:'no-store',body:JSON.stringify(body),signal:controller.signal})
   if(!res.ok)throw Error()
   const text=await res.text()
   return text?JSON.parse(text):null
  }finally{clearTimeout(timer)}
 }
 const rpc=(name,data)=>api('rpc/tv_'+name,'POST',data)
 const path='tv_stage?room=eq.'+encodeURIComponent(room)
 const live=g=>g?.state==='live'&&g.invited===true&&g.confirmed===true&&typeof g.video==='boolean'
 async function stage(){
  const rows=await api(path+'&select=invited,confirmed,state,video,muted')
  if(!Array.isArray(rows)||rows.length>1)throw Error()
  return rows[0]
 }
 function halt(){
  generation++
  peer?.stop();peer=null;paused=false;linked=false
 }
 function button(label,action){
  const b=document.createElement('button')
  b.type='button';b.textContent=label
  b.onclick=async()=>{
   if(pending||stopped||!root.contains(b))return
   const stamp=++generation
   pending=true
   try{await action(stamp)}
   catch{if(stamp===generation&&!stopped){halt();root.textContent=t('Échec','Failed','فشل')}}
   finally{pending=false;refresh()}
  }
  root.append(b)
 }
 function render(g){
  root.replaceChildren()
  if(!live(g)||g.video!==mode)halt()
  if(!g){button(t('Demander la parole','Request to speak','طلب التحدث'),()=>api('tv_stage','POST',{room}));return}
  if(g.state==='waiting'&&g.invited===true&&g.confirmed===false){
   button(t('Accepter en audio','Accept audio','قبول صوتي'),()=>rpc('confirm',{p_room:room,p_video:false}))
   button(t('Accepter en vidéo','Accept video','قبول فيديو'),()=>rpc('confirm',{p_room:room,p_video:true}))
  }else if(live(g)){
   if(g.muted!==false){
    // The studio can silence the microphone. Only the guest can switch it back on.
    paused=true
    peer?.mute(true)
    root.textContent=t('Micro coupé en régie','Muted by studio','الاستوديو كتم الصوت')
   }else if(!peer){
    button(g.video?t('Activer micro et caméra','Start mic and camera','تفعيل الميكروفون والكاميرا'):t('Activer le micro','Start microphone','تفعيل الميكروفون'),async stamp=>{
     const fresh=await stage()
     if(stopped||stamp!==generation||document.hidden||!live(fresh)||fresh.video!==g.video||fresh.muted!==false)return
     mode=g.video;paused=false
     // Camera permission may arrive long after the initial click. Verify consent
     // again before sending the offer and before applying the studio answer.
     const guardedSignal=async(name,data)=>{
      if(data.p_action==='leave')return rpc(name,data)
      const answer=data.p_action==='response'
      const reply=answer?await rpc(name,data):null
      if(!answer||reply?.sdp){
       const grant=await stage()
       if(peer!==active||stopped||document.hidden||!live(grant)||grant.video!==g.video||grant.muted!==false)throw Error('consent changed')
      }
      return answer?reply:rpc(name,data)
     }
     const active=guest(room,auth.user.id,guardedSignal)
     peer=active
     render(fresh)
     // Leave remains available while the permission dialog or ICE is pending.
     active.start(mode).then(()=>{
      if(peer===active){linked=true;refresh()}
     }).catch(()=>{
      if(peer===active){halt();refresh()}
     })
    })
   }else{
    root.textContent=linked?t('Liaison régie','Studio link','اتصال الاستوديو'):t('Connexion à la régie','Connecting to studio','جارٍ الاتصال بالاستوديو')
    button(paused?t('Réactiver le micro','Resume microphone','إعادة تشغيل الميكروفون'):t('Couper mon micro','Mute my microphone','كتم الميكروفون'),async stamp=>{
     if(!paused){
      paused=true;peer.mute(true)
     }else{
      const fresh=await stage()
      if(stamp!==generation||!peer||document.hidden||!live(fresh)||fresh.video!==mode||fresh.muted!==false)return
      paused=false;peer.mute(false)
     }
     render(g)
    })
   }
   if(peer)button(t('Arrêter la capture','Stop sharing','إيقاف المشاركة'),()=>{halt();render(g)})
  }else root.textContent=t('En attente','Waiting','انتظار')
  button(t('Quitter','Leave','خروج'),()=>{halt();root.replaceChildren();return api(path,'DELETE')})
 }
 async function refresh(){
  if(stopped||pending||checking||document.hidden)return
  const stamp=generation
  checking=true
  try{
   const g=await stage()
   if(stamp===generation&&!stopped&&!pending)render(g)
  }catch{
   if(stamp===generation&&!stopped){halt();root.textContent=t('Régie indisponible','Studio unavailable','الاستوديو غير متاح')}
  }finally{checking=false}
 }
 function hide(){halt();root.replaceChildren()}
 function visibility(){if(document.hidden)hide();else refresh()}
 const timer=setInterval(refresh,2500)
 document.addEventListener('visibilitychange',visibility)
 window.addEventListener('pagehide',hide)
 window.addEventListener('pageshow',refresh)
 refresh()
 return ()=>{
  stopped=true
  document.removeEventListener('visibilitychange',visibility)
  window.removeEventListener('pagehide',hide)
  window.removeEventListener('pageshow',refresh)
  clearInterval(timer);hide()
 }
}
