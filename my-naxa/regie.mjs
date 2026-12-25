import {chat} from '../web/chat.mjs'
import {createMixer} from './mixer.mjs'
import {receivers} from '../web/rtc.mjs'
import {endpoint,key} from '../web/config.mjs'
export function mountRegie(root,session,onOutput,iceServers=[]){
 const node=(tag,text)=>{const el=document.createElement(tag);el.textContent=text;return el}
 const moderation=node('div','')
 let activeChat=null,disposeChat
 function stopChat(){disposeChat?.();activeChat=null}
 const media=node('div','')
 const preview=node('div','')
 const mixer=createMixer(preview,media,onOutput)
 const links=receivers(media,(method,body)=>rpc(method,body),iceServers)
 const status=node('p',''),list=node('div','')
 status.role='status'
 let running=false,disposed=false,epoch=0
 const blocked=new Set()
 const network=new Set()
 function interrupt(){epoch++;for(const controller of network)controller.abort();network.clear();running=false;stopChat();mixer.halt();links.clear()}
 async function rpc(method,body){
  const stamp=epoch
  const token=await session()
  if(!token||disposed||stamp!==epoch||!endpoint.startsWith('https://'))throw Error()
  const controller=new AbortController()
  network.add(controller)
  const timeout=setTimeout(()=>controller.abort(),7000)
  try{
  const response=await fetch(endpoint+'/rest/v1/rpc/tv_'+method,{method:'POST',signal:controller.signal,cache:'no-store',headers:{apikey:key,Authorization:'Bearer '+token,'Content-Type':'application/json'},body:JSON.stringify(body)})
  if(!response.ok||disposed||stamp!==epoch)throw Error()
  if(method==='console'||method==='signal'||method==='chat')return await response.json()
  }finally{clearTimeout(timeout);network.delete(controller)}
 }
 function button(label,fn){
  const el=node('button',label)
  el.type='button'
  el.onclick=fn
  return el
 }
 function room(c){
  const section=node('section','')
  const cmd=(label,command,guest=null)=>button(label,()=>{
   if(command==='stop'&&!confirm('Fermer la file et retirer tous les intervenants ?'))return
   run({p_room:c.id,p_command:command,p_guest:guest})
  })
  section.append(node('h2',c.name),c.active?cmd('Arrêt d’urgence','stop'):cmd('Ouvrir les demandes','open'))
  if(c.active)section.append(button('Prévisualiser et mixer',()=>{mixer.select(c.id);mixer.update([c])}))
  if(c.active)section.append(button('Modérer · '+c.name,()=>{stopChat();activeChat=c.id;disposeChat=chat(moderation,c.id,rpc,0,true)}))
  for(const [i,g] of c.guests.entries()){
   const row=node('article','')
   const live=g.state==='live'
   row.append(node('strong',(live?'Antenne '+g.seat:'File '+(i+1))+' · '+g.viewer.slice(0,8)))
   if(live){
    row.append(node('p',(g.video?'Vidéo':'Audio')+(g.muted?' · muet':'')))
    if(!g.muted)row.append(cmd('Couper le micro','mute',g.viewer))
    row.append(cmd('Retour en attente','return',g.viewer))
   }else if(!g.invited)row.append(cmd('Inviter','invite',g.viewer))
   else if(!g.confirmed)row.append(node('p','Confirmation attendue'))
   else if(c.guests.filter(x=>x.state==='live').length<3)row.append(cmd(g.video?'Admettre en vidéo':'Admettre en audio','admit',g.viewer))
   else row.append(node('p','Trois places occupées'))
   row.append(cmd('Retirer','remove',g.viewer))
   section.append(row)
  }
  return section
 }
 async function run(command){
  if(disposed)return
  if(command?.p_command==='stop'){
   // Silence locally before sending the command. Keep this room quarantined until
   // the console observes closure, even when an older read completes late.
   blocked.add(command.p_room)
   interrupt()
   list.replaceChildren()
   status.textContent='Arrêt en cours de vérification'
  }else if(running){
   if(command){
    const scheduled=epoch
    setTimeout(()=>{if(epoch===scheduled)run(command)},200)
   }
   return
  }
  const stamp=epoch
  running=true
  try{
   if(command)await rpc('direct',command)
   if(disposed||stamp!==epoch)return
   const snapshot=await rpc('console',{})
   if(disposed||stamp!==epoch)return
   if(!Array.isArray(snapshot))throw Error()
   for(const room of snapshot)if(room.active===false)blocked.delete(room.id)
   const rooms=snapshot.filter(room=>!blocked.has(room.id))
   if(activeChat&&!rooms.some(c=>c.id===activeChat&&c.active))stopChat()
   list.replaceChildren(...rooms.map(room))
   mixer.update(rooms)
   await links.sync(rooms)
   if(disposed||stamp!==epoch)return
   mixer.update(rooms)
   status.textContent=blocked.size?'Arrêt non confirmé. Flux local coupé.':rooms.length?'':'Aucun direct autorisé'
  }catch{
   if(disposed||stamp!==epoch)return
   stopChat();mixer.halt();links.clear()
   list.replaceChildren()
   status.textContent='Commande ou accès indisponible. Vérifiez la session Régisseur.'
  }finally{if(epoch===stamp)running=false}
 }
 root.replaceChildren(node('h1','My NAXA · Régie TV'),status,preview,media,moderation,button('Actualiser',()=>run()),list)
 run()
 const timer=setInterval(()=>run(),5000)
 return ()=>{disposed=true;interrupt();clearInterval(timer);root.replaceChildren()}
}