export function chat(root,id,call,lang=0,operator=false){
 const t=(...words)=>words[lang]
 const node=(tag,text)=>{const el=document.createElement(tag);el.textContent=text;return el}
 const list=node('div',''),status=node('div',''),tools=node('div','')
 status.role='status'
 let closed=false,busy=false,paused=false,version=''
 function btn(label,action){
  const b=node('button',label);b.type='button';b.onclick=action;return b
 }
 const rpc=(action,message=null,body=null)=>call('chat',{p_room:id,p_command:action,p_message:message,p_body:body})
 async function refresh(action,msg,text){
  if(closed||busy||paused)return
  busy=true
  try{
   if(action)await rpc(action,msg,text)
   if(closed)return
   if(action==='post')input.value=''
   const rows=await rpc(operator?'queue':'list')
   if(closed||paused)return
   status.textContent=''
   tools.hidden=false
   const next=JSON.stringify(rows)
   if(next===version)return
   version=next
   list.replaceChildren(...rows.map(m=>{
    const row=node('article','')
    if(m.flagged)row.append(node('b',t('Signalé · ','Reported · ','تم الإبلاغ · ')))
    row.append(node('span',m.body))
    if(m.state==='pending')row.append(node('small',t(' · En attente',' · Pending',' · انتظار')))
    if(operator){
     if(m.state==='pending'||m.flagged)row.append(btn(t('Approuver','Approve','موافقة'),()=>refresh('approve',m.id)))
     row.append(btn(t('Masquer','Hide','إخفاء'),()=>refresh('hide',m.id)),btn(t('Exclure du chat','Ban from chat','استبعاد من الدردشة'),()=>{if(confirm(t('Exclure cet auteur du chat de cette émission ?','Ban this author from the programme chat?','هل تريد استبعاد هذا المستخدم من دردشة البرنامج؟')))refresh('ban',m.id)}))
    }else if(!m.mine){
     row.append(btn(t('Signaler','Report','إبلاغ'),()=>refresh('report',m.id)),btn(t('Bloquer','Block','حظر'),()=>refresh('block',m.id)))
    }
    return row
   }))
  }catch{
   if(!action){tools.hidden=true;list.replaceChildren();version=''}
   status.textContent=t('Discussion indisponible ou action refusée','Chat unavailable or action declined','الدردشة غير متاحة')
  }finally{busy=false}
 }
 const input=node('input','')
 input.maxLength=280
 input.placeholder=t('Message public modéré','Moderated public message','رسالة عامة خاضعة للإشراف')
 input.setAttribute('aria-label',input.placeholder)
 if(!operator){
  const send=()=>{if(input.value.trim())refresh('post',null,input.value.trim())}
  input.onkeydown=e=>{if(e.key==='Enter')send()}
  tools.append(input,btn(t('Envoyer','Send','إرسال'),send))
  for(const emoji of ['👏','❤️','😂','🔥'])tools.append(btn(emoji,()=>refresh('post',null,emoji)))
 }
 tools.hidden=true
 const toggle=btn(t('Masquer la discussion','Hide chat','إخفاء الدردشة'),()=>{
  paused=!paused;list.hidden=paused;tools.hidden=paused
  toggle.textContent=paused?t('Afficher la discussion','Show chat','عرض الدردشة'):t('Masquer la discussion','Hide chat','إخفاء الدردشة')
  if(!paused)refresh()
 })
 root.replaceChildren(toggle,status,list,tools)
 refresh()
 const timer=setInterval(()=>refresh(),3000)
 return ()=>{closed=true;clearInterval(timer);root.replaceChildren()}
}