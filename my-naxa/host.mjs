import {mountRegie} from './regie.mjs'
import {endpoint,key} from '../web/config.mjs'

// The host supplies its end-user session and an authorised media transport.
// No service key, account id or role from the browser grants operator access.
export async function openStudio(element,{session,onSessionChange,publish,iceServers=[]}){
 let disposed=false,generation=0,unmount,unsubscribe,active,pending,account
 const panel=document.createElement('section')
 const controls=document.createElement('div')
 const state=document.createElement('p')
 state.role='status'
 function cut(){
  ++generation
  pending?.abort();pending=null
  const finish=active;active=null
  controls.replaceChildren()
  try{finish?.()}catch{state.textContent='Vérifier l’arrêt de la diffusion.'}
 }
 function close(){
  if(disposed)return
  disposed=true
  window.removeEventListener('pagehide',close)
  cut();unmount?.();unsubscribe?.();element.replaceChildren()
 }
 async function token(){
  const value=await session()
  if(disposed||!value?.user?.id||!value.access_token||(account&&account!==value.user.id)){
   close();throw Error('Session indisponible')
  }
  account=value.user.id
  return value.access_token
 }
 async function rooms(){
  if(!endpoint.startsWith('https://'))throw Error('Configuration requise')
  const access=await token()
  const r=await fetch(endpoint+'/rest/v1/rpc/tv_console',{method:'POST',headers:{apikey:key,Authorization:'Bearer '+access,'Content-Type':'application/json'},body:'{}',cache:'no-store',signal:AbortSignal.timeout(8000)})
  if(!r.ok)throw Error('Accès Régisseur requis')
  return r.json()
 }
 function preview(id,stream){
  cut()
  const stamp=generation
  const start=document.createElement('button')
  start.textContent='Mettre à l’antenne'
  start.disabled=typeof publish!=='function'
  state.textContent=start.disabled?'Transport de diffusion indisponible.':'Prévisualisation privée'
  const stop=document.createElement('button')
  stop.textContent='Retirer de l’antenne'
  stop.onclick=()=>{cut();state.textContent='Sortie arrêtée'}
  start.onclick=async()=>{
   if(stamp!==generation||disposed||start.disabled)return
   start.disabled=true
   try{
    const allowed=(await rooms()).some(room=>room.id===id&&room.active)
    if(stamp!==generation||disposed)return
    if(!allowed||!stream.active)throw Error()
    pending=new AbortController()
    const finish=await publish(id,stream,pending.signal)
    if(stamp!==generation||disposed){finish?.();return}
    if(typeof finish!=='function')throw Error()
    active=finish
    state.textContent='À l’antenne'
   }catch{if(stamp===generation){cut();state.textContent='Diffusion refusée ou interrompue'}}
  }
  controls.replaceChildren(start,stop)
  return ()=>{if(generation===stamp){cut();state.textContent='Sortie arrêtée'}}
 }
 await rooms()
 if(disposed)throw Error('Session expirée')
 unsubscribe=onSessionChange(next=>{if(next?.user?.id!==account||!next?.access_token)close()})
 if(disposed){unsubscribe?.();throw Error('Session expirée')}
 window.addEventListener('pagehide',close)
 element.replaceChildren(panel,controls,state)
 unmount=mountRegie(panel,token,preview,iceServers)
 return close
}