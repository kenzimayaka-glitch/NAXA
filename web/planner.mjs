import {endpoint,key} from './config.mjs'
export function planner(root,session,lang,channels,recheck){
 const t=(...labels)=>labels[lang]
 const formatter=new Intl.DateTimeFormat(['fr','en','ar'][lang],{timeZone:'Africa/Douala',weekday:'short',day:'numeric',month:'short',hour:'2-digit',minute:'2-digit'})
 const node=(tag,value)=>{const el=document.createElement(tag);el.textContent=value;return el}
 let disposed=false,busy=false
 async function request(path,method='GET',body){
  const controller=new AbortController()
  const timer=setTimeout(()=>controller.abort(),7000)
  try{
  const response=await fetch(endpoint+'/rest/v1/'+path,{method,signal:controller.signal,headers:{apikey:key,Authorization:'Bearer '+session.access_token,'Content-Type':'application/json'},cache:'no-store',body:JSON.stringify(body)})
  if(!response.ok)throw Error()
  if(method==='GET')return await response.json()
  }finally{clearTimeout(timer)}
 }
 const status=node('div','')
 status.role='status'
 const panel=node('div','')
 root.replaceChildren(status,panel)
 const matching=(plans,id,kind)=>plans.filter(p=>p.event===id&&p.kind===kind)
 const permitted=(slot,list)=>{
  const limits=session.user?.app_metadata?.tv_policy
  if(limits!==undefined){
   const rights=limits?.grants?.filter(g=>g.id===slot.channel)
   if(rights?.length!==1||!(Date.parse(rights[0].valid_until)>=Date.parse(slot.ends_at)))return []
  }
  return list.filter(c=>c.id===slot.channel&&Date.parse(c.valid_until)>=Date.parse(slot.ends_at))
 }
 function action(id,kind,remove,slot){
  const label=kind==='reminder'?t('Rappel','Reminder','تذكير'):t('Enregistrement','Recording','تسجيل')
  const b=node('button',remove?t('Retirer','Remove','حذف')+' · '+label:label)
  b.onclick=()=>refresh({id,kind,remove,slot})
  return b
 }
 async function read(){
  const [shows,plans]=await Promise.all([request('tv_schedule?select=id,channel,title,starts_at,ends_at,recordable&order=starts_at'),request('tv_agenda?select=event,kind,title,starts_at,status&order=starts_at')])
  if(!Array.isArray(shows)||!Array.isArray(plans))throw Error()
  return [shows,plans]
 }
 async function refresh(change){
  if(disposed||busy)return
  busy=true
  panel.inert=true
  try{
   let [shows,plans]=await read()
   if(disposed)return
   let message=''
   if(change){
    const {id,kind,remove,slot}=change
    const prior=slot&&permitted(slot,channels)
    channels=await recheck()
    if(disposed)return
    const found=matching(plans,id,kind)
    if(found.length>1)throw Error()
    const changed=t('Programme ou accès modifié. Vérifiez le guide.','Programme or access changed. Check the guide.','تغيّر البرنامج أو الإذن. تحقق من الدليل.')
    const verify=()=>matching(plans,id,kind).length===(remove?0:1)
    const sameSlot=()=>{
     const fresh=shows.filter(s=>s.id===id)
     if(fresh.length!==1||prior.length!==1)return false
     const show=fresh[0]
     if(!['id','channel','title','starts_at','ends_at'].every(k=>slot[k]===show[k])||
        Date.parse(show.starts_at)<=Date.now()||!(Date.parse(show.ends_at)>Date.parse(show.starts_at))||
        (kind==='record'&&show.recordable!==true))return false
     const allowed=permitted(show,channels)
     return allowed.length===1&&allowed[0].url===prior[0].url&&allowed[0].kind===prior[0].kind
    }
    if(!remove&&!sameSlot())message=changed
    else if(!verify()){
     // No POST retry on an ambiguous network response. Read before any new user choice.
     try{
      if(remove)await request('tv_agenda?event=eq.'+encodeURIComponent(id)+'&kind=eq.'+kind,'DELETE')
      else await request('tv_agenda','POST',{event:id,kind})
     }catch{}
     if(disposed)return
     ;[shows,plans]=await read()
     if(disposed)return
     if(!verify())message=t('Modification non confirmée. Vérifiez votre agenda.','Change unconfirmed. Check your schedule.','لم يتأكد التعديل. تحقق من جدولك.')
    }
   }
   const fragment=document.createDocumentFragment()
   fragment.append(node('h2',t('Mon agenda','My schedule','جدولي')))
   const states={scheduled:t('Prévu','Scheduled','مجدول'),recording:t('En cours','Recording','تسجيل'),ready:t('Disponible','Ready','جاهز'),withdrawn:t('Retiré','Withdrawn','مسحوب'),failed:t('Échec','Failed','فشل')}
   for(const p of plans){
    const candidates=shows.filter(s=>s.id===p.event)
    const slot=candidates[0]
    const visible=candidates.length===1&&permitted(slot,channels).length===1
    const changed=visible&&(p.title!==slot.title||Date.parse(p.starts_at)!==Date.parse(slot.starts_at))
    const label=!visible?t('Programme indisponible','Programme unavailable','البرنامج غير متاح')
     :changed?t('Programme modifié · Vérifiez le guide','Programme changed · Check the guide','تغيّر البرنامج · تحقق من الدليل')
     :slot.title
    const row=node('article',formatter.format(new Date(p.starts_at))+' · '+label+' · '+states[p.status])
    row.append(action(p.event,p.kind,true));fragment.append(row)
   }
   if(!plans.length)fragment.append(node('small',t('Agenda vide','No plans','لا مواعيد')))
   fragment.append(node('h2',t('Guide · Douala','Guide · Douala','دليل دوالا')))
   for(const s of shows){
    const allowed=permitted(s,channels)
    if(allowed.length!==1||!(Date.parse(s.ends_at)>Date.now()))continue
    const channel=allowed[0]
    const row=node('article','')
    row.append(node('small',channel.name+' · '+formatter.format(new Date(s.starts_at))),node('h3',s.title))
    if(Date.parse(s.starts_at)>Date.now())for(const k of s.recordable===true?['reminder','record']:['reminder']){
     if(!plans.some(p=>p.event===s.id&&p.kind===k))row.append(action(s.id,k,false,s))
    }
    fragment.append(row)
   }
   panel.replaceChildren(fragment)
   status.textContent=message
  }catch{
   if(disposed)return
   status.textContent=t('Agenda indisponible','Schedule unavailable','الجدول غير متاح')
   const retry=node('button',t('Relire l’agenda','Reload schedule','إعادة تحميل الجدول'))
   retry.onclick=()=>refresh()
   panel.replaceChildren(retry)
  }
  finally{busy=false;panel.inert=false}
 }
 refresh()
 const timer=setInterval(()=>refresh(),60000)
 return ()=>{disposed=true;clearInterval(timer);root.replaceChildren()}
}