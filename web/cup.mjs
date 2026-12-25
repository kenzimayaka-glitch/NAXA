import {duel} from './quiz.mjs'
import {endpoint,key} from './config.mjs'
export function mountCup(root,session,lang){
 const t=(...words)=>words[lang]
 const node=(tag,value='')=>{const el=document.createElement(tag);el.textContent=value;return el}
 function field(label,max=80){
  const el=node('input');el.placeholder=label;el.setAttribute('aria-label',label);el.maxLength=max
  return el
 }
 function button(label,action){
  const el=node('button',label);el.type='button';el.onclick=action;return el
 }
 const title=field(t('Nom du tournoi','Tournament name','اسم البطولة'))
 const capacity=field(t('Places','Places','المقاعد'))
 capacity.type='number';capacity.min=2;capacity.max=16;capacity.value=4
 const invite=field(t('Code privé','Private code','الرمز الخاص'))
 const nick=field(t('Pseudonyme','Nickname','الاسم المستعار'),24)
 const error=node('p');error.role='status'
 const panel=node('div')
 const description=node('p',t('Morpion · toutes rondes. 3 points par victoire, 1 par nul. Le créateur arbitre et ne joue pas.','Three in a row · round robin. Win 3, draw 1. The organiser referees and cannot play.','ثلاثة في صف · دوري. ٣ للفوز و١ للتعادل. المنظم حكم ولا يلعب.'))
 const controls=node('div')
 const resumeKey='cup-'+session.user.id
 invite.value=localStorage.getItem(resumeKey)||''
 let cup=null,busy=false,closed=false,last=''
 async function act(action,game=null,data={}){
  if(closed||busy)return
  busy=true
  try{
   const res=await fetch(endpoint+'/rest/v1/rpc/tv_play',{method:'POST',cache:'no-store',headers:{apikey:key,Authorization:'Bearer '+session.access_token,'Content-Type':'application/json'},body:JSON.stringify({p_action:action,p_cup:action==='create'?null:cup||invite.value.trim(),p_game:game,p_data:data})})
   if(!res.ok)throw Error()
   const value=await res.json()
   if(closed)return
   error.textContent=''
   cup=value.id
   invite.value=cup
   localStorage.setItem(resumeKey,cup)
   if(JSON.stringify(value)!==last){render(value);last=JSON.stringify(value)}
  }catch{if(!closed)error.textContent=t('Action refusée ou connexion indisponible. Actualisez le tournoi.','Action unavailable. Refresh the tournament.','تعذر الإجراء. حدّث البطولة.')}
  finally{busy=false}
 }
 controls.append(title,capacity,button(t('Créer','Create','إنشاء'),()=>act('create',null,{title:title.value,capacity:Number(capacity.value)})),node('hr'),invite,nick,button(t('Rejoindre','Join','انضمام'),()=>act('join',null,{nick:nick.value})),button(t('Reprendre','Resume','متابعة'),()=>act('read')))
 root.replaceChildren(node('h2','NAXA Play'),description,controls,error,panel)
 function render(s){
  controls.hidden=true
  const phase={open:t('Inscriptions','Registration','التسجيل'),playing:t('En jeu','Playing','اللعب'),published:t('Palmarès','Results','النتائج'),cancelled:t('Annulé','Cancelled','ملغاة')}
  const code=node('code',s.id)
  code.style.overflowWrap='anywhere'
  panel.replaceChildren(node('h3',s.title+' · '+phase[s.phase]),code,button(t('Copier le code','Copy code','نسخ الرمز'),()=>navigator.clipboard.writeText(s.id).catch(()=>code.focus())),button(t('Fermer','Close','إغلاق'),()=>{
   if(busy)return
   cup=null;last='';panel.replaceChildren();controls.hidden=false
  }))
  const list=node('ol')
  for(const p of s.players)list.append(node('li',p.nick+(p.ready?' ✓':'')+' · '+p.points+' pts'))
  panel.append(list)
  if(s.phase==='open'){
   if(s.host){
    const start=button(t('Démarrer','Start','ابدأ'),()=>act('start'))
    start.disabled=s.players.length<2||s.players.some(p=>!p.ready)
    panel.append(start)
   }else if(s.players.some(p=>p.mine&&!p.ready))panel.append(button(t('Confirmer ma présence','Check in','تأكيد الحضور'),()=>act('ready')))
  }
  const reason=()=>prompt(t('Motif (3 à 280 caractères)','Reason (3–280 characters)','السبب (٣ إلى ٢٨٠ حرفاً)'))?.trim()
  if(s.host&&['open','playing'].includes(s.phase))panel.append(button(t('Annuler le tournoi','Cancel tournament','إلغاء البطولة'),()=>{const text=reason();if(text)act('cancel',null,{reason:text})}))
  for(const match of s.matches){
   const card=node('article')
   card.append(node('h3','X · '+match.x+' / O · '+match.o))
   const board=node('div')
   board.style.cssText='display:grid;grid-template-columns:repeat(3,1fr);max-width:300px;direction:ltr'
   for(const [i,cell] of [...match.board].entries()){
    const place=button(cell==='.'?String(i+1):cell,()=>act('move',match.id,{cell:i+1}))
    place.disabled=s.phase!=='playing'||cell!=='.'||!!match.result||match.side!==match.turn
    place.setAttribute('aria-label',t('Case ','Cell ','خانة ')+(i+1)+' '+cell)
    board.append(place)
   }
   card.append(board)
   if(!match.result)card.append(node('p',t('Tour de ','Turn · ','الدور ')+match.turn))
   else{
    card.append(node('p',t('Résultat · ','Result · ','النتيجة ')+match.result+(match.closed?' ✓':'')))
    if(match.reason)card.append(node('p',match.reason))
    if(match.decision)card.append(node('p',match.decision))
    if(s.phase==='playing'&&!match.closed){
     if(match.disputed&&s.host){
      for(const result of ['X','=','O'])card.append(button(t('Décider ','Rule ','قرار ')+result,()=>{const text=reason();if(text)act('resolve',match.id,{result,reason:text})}))
     }else if(match.side&&!match.disputed){
      card.append(button(t('Confirmer','Confirm','تأكيد'),()=>act('accept',match.id)),button(t('Contester','Dispute','اعتراض'),()=>{const text=reason();if(text)act('challenge',match.id,{reason:text})}))
     }
    }
   }
   panel.append(card)
  }
  if(s.host&&s.phase==='playing'&&s.matches.length&&s.matches.every(m=>m.closed))panel.append(button(t('Publier le palmarès','Publish results','نشر النتائج'),()=>act('publish')))
 }
 const closeDuel=duel(root,session,lang)
 const timer=setInterval(()=>{if(cup&&!document.hidden)act('read')},4000)
 return ()=>{closed=true;closeDuel();clearInterval(timer);root.replaceChildren()}
}