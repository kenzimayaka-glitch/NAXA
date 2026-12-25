import * as config from './config.mjs'
export async function alerts(root,user,lang){
 const label=(...words)=>words[lang]
 if(!config.vapidPublicKey||!navigator.serviceWorker||!('PushManager' in window)||!('Notification' in window))return
 const registration=await navigator.serviceWorker.ready
 if(!root.isConnected)return
 const control=document.createElement('button')
 const status=document.createElement('span')
 status.role='status'
 let sub=await registration.pushManager.getSubscription()
 const render=()=>{control.textContent=sub?label('Désactiver les alertes','Disable release alerts','إيقاف التنبيهات'):label('Activer les alertes','Enable release alerts','تفعيل التنبيهات')}
 async function save(value,enable){
  const response=await fetch(config.endpoint+'/rest/v1/rpc/tv_subscribe',{method:'POST',cache:'no-store',headers:{apikey:config.key,Authorization:'Bearer '+user.access_token,'Content-Type':'application/json'},body:JSON.stringify({p_subscription:value.toJSON(),p_locale:['fr','en','ar'][lang],p_enable:enable})})
  if(!response.ok)throw Error()
 }
 control.onclick=async()=>{
  control.disabled=true;status.textContent=''
  try{
   if(sub){
    await save(sub,false)
    await sub.unsubscribe()
    sub=null
   }else{
    if(await Notification.requestPermission()!=='granted'||!root.isConnected)throw Error()
    const key=config.vapidPublicKey.replace(/-/g,'+').replace(/_/g,'/')
    const value=await registration.pushManager.subscribe({userVisibleOnly:true,applicationServerKey:Uint8Array.from(atob(key),c=>c.charCodeAt(0))})
    try{if(!root.isConnected)throw Error();await save(value,true);sub=value}
    catch{await value.unsubscribe();throw Error()}
   }
  }catch{status.textContent=label('Alertes indisponibles','Alerts unavailable','التنبيهات غير متاحة')}
  finally{render();control.disabled=false}
 }
 render()
 root.replaceChildren(control,status)
}