import {endpoint,key} from './config.mjs'
export function planner(root,session,lang,channels){
 const t=(...labels)=>labels[lang]
 const formatter=new Intl.DateTimeFormat(['fr','en','ar'][lang],{timeZone:'Africa/Douala',weekday:'short',day:'numeric',month:'short',hour:'2-digit',minute:'2-digit'})
 const node=(tag,value)=>{const el=document.createElement(tag);el.textContent=value;return el}
 let disposed=false,busy=false
 async function request(path,method='GET',body){
  const response=await fetch(endpoint+'/rest/v1/'+path,{method,headers:{apikey:key,Authorization:'Bearer '+session.access_token,'Content-Type':'application/json'},cache:'no-store',body:JSON.stringify(body)})
  if(!response.ok)throw Error()
  if(method==='GET')return response.json()
 }
 const status=node('div','')
 status.role='status'
 const panel=node('div','')
 root.replaceChildren(status,panel)
 function action(id,kind,remove){
  const label=kind==='reminder'?t('Rappel','Reminder','تذكير'):t('Enregistrement','Recording','تسجيل')
  const b=node('button',remove?t('Retirer','Remove','حذف')+' · '+label:label)
  b.onclick=()=>refresh(()=>remove?request('tv_agenda?event=eq.'+encodeURIComponent(id)+'&kind=eq.'+kind,'DELETE'):request('tv_agenda','POST',{event:id,kind}))
  return b
 }
 async function refresh(change){
  if(disposed||busy)return
  busy=true
  panel.inert=true
  try{
   if(change)await change()
   const [shows,plans]=await Promise.all([request('tv_schedule?select=id,channel,title,starts_at,ends_at,recordable&order=starts_at'),request('tv_agenda?select=event,kind,title,starts_at,status&order=starts_at')])
   if(disposed)return
   const fragment=document.createDocumentFragment()
   fragment.append(node('h2',t('Mon agenda','My schedule','جدولي')))
   const states={scheduled:t('Prévu','Scheduled','مجدول'),recording:t('En cours','Recording','تسجيل'),ready:t('Disponible','Ready','جاهز'),withdrawn:t('Retiré','Withdrawn','مسحوب'),failed:t('Échec','Failed','فشل')}
   for(const p of plans){
    const slot=shows.find(s=>s.id===p.event)
    const visible=slot&&channels.some(c=>c.id===slot.channel&&Date.parse(c.valid_until)>=Date.parse(slot.ends_at))
    const label=visible?p.title:t('Programme indisponible','Programme unavailable','البرنامج غير متاح')
    const row=node('article',formatter.format(new Date(p.starts_at))+' · '+label+' · '+states[p.status])
    row.append(action(p.event,p.kind,true));fragment.append(row)
   }
   if(!plans.length)fragment.append(node('small',t('Agenda vide','No plans','لا مواعيد')))
   fragment.append(node('h2',t('Guide · Douala','Guide · Douala','دليل دوالا')))
   for(const s of shows){
    const channel=channels.find(c=>c.id===s.channel && Date.parse(c.valid_until)>=Date.parse(s.ends_at))
    if(!channel||Date.parse(s.ends_at)<=Date.now())continue
    const row=node('article','')
    row.append(node('small',channel.name+' · '+formatter.format(new Date(s.starts_at))),node('h3',s.title))
    if(Date.parse(s.starts_at)>Date.now())for(const k of s.recordable?['reminder','record']:['reminder']){
     if(!plans.some(p=>p.event===s.id&&p.kind===k))row.append(action(s.id,k,false))
    }
    fragment.append(row)
   }
   panel.replaceChildren(fragment)
   status.textContent=''
  }catch{status.textContent=t('Agenda indisponible','Schedule unavailable','الجدول غير متاح')}
  finally{busy=false;panel.inert=false}
 }
 refresh()
 const timer=setInterval(()=>refresh(),60000)
 return ()=>{disposed=true;clearInterval(timer);root.replaceChildren()}
}