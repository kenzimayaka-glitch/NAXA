import {endpoint,key} from './config.mjs'
export function duel(root,session,lang){
 const t=(...v)=>v[lang]
 const el=(tag,text='')=>{const n=document.createElement(tag);n.textContent=text;return n}
 const button=(label,fn)=>{const b=el('button',label);b.type='button';b.onclick=fn;return b}
 const details=el('details'),body=el('div'),status=el('div')
 details.id='quiz'
 status.role='status'
 const announcement=el('div')
 announcement.setAttribute('role','status')
 announcement.setAttribute('aria-atomic','true')
 const announce=message=>{announcement.textContent=message}

 details.append(el('summary',t('Duel quiz privé','Private quiz duel','تحدي خاص')),body,announcement,status)
 root.append(details)
 let room='',closed=false,busy=false,view=''
 const abort=new AbortController()
 function lobby(){
  announce("")
  const code=el('input')
  code.placeholder=t('Code du duel','Duel code','رمز التحدي')
  code.setAttribute('aria-label',code.placeholder)
  code.maxLength=36
  body.replaceChildren(el('p',t('Deux joueurs · 5 questions · 20 s chacune · 1 point par bonne réponse · égalité possible. Départ dès la connexion du second joueur.','Two players · 5 questions · 20 s each · 1 point per correct answer · ties allowed. Starts when the second player joins.','لاعبان · ٥ أسئلة · ٢٠ ثانية للسؤال · نقطة للصواب · التعادل ممكن. تبدأ اللعبة بانضمام اللاعب الثاني.')),
   button(t('Culture générale','General knowledge','ثقافة عامة'),()=>act('create',{p_game:6})),
   button(t('Afrique et Cameroun','Africa and Cameroon','أفريقيا والكاميرون'),()=>act('create',{p_game:7})),code,
   button(t('Rejoindre le duel','Join duel','انضمام للتحدي'),()=>act('join',{p_room:code.value.trim()})))
 }
 let timer,finished=false,lastRound=0
 function render(s){
  const stamp=JSON.stringify({...s,seconds:0})
  if(view===stamp){if(timer)timer.textContent=s.seconds+' s';return}
  view=stamp
  body.replaceChildren(el('code',room))
  finished=s.done
  if(s.done){announce(t('Partie terminée','Game over','انتهت اللعبة'));body.append(el('p',t('Votre score','Your score','نتيجتك')+' · '+s.mine+' / '+s.other))
   for(const [i,item] of s.review.entries()){
    const card=el('article')
    card.append(el('h3',(i+1)+'. '+item.prompt[lang]),
     el('p',t('Votre réponse','Your answer','إجابتك')+' · '+(item.picked?.[lang]??t('Sans réponse','No answer','بدون إجابة'))),
     el('p',t('Bonne réponse','Correct answer','الإجابة الصحيحة')+' · '+item.answer[lang]))
    body.append(card)
   }
  }
  else if(s.waiting)body.append(el('p',t('En attente du second joueur','Waiting for challenger','بانتظار اللاعب الثاني')))
  else{
   timer=el('span',s.seconds+' s')
   timer.setAttribute('role','timer')
   timer.setAttribute('aria-live','off')
   body.append(timer,el('h3',s.round+'/5 · '+s.prompt[lang]))
   if(lastRound!==s.round){
    lastRound=s.round
    announce(t('Question','Question','السؤال')+' '+s.round+' / 5')
   }else if(s.answered)announce(t('Réponse enregistrée','Answer saved','تم حفظ الإجابة'))
   s.options.forEach((option,index)=>{
    const b=button(option[lang],()=>act('answer',{p_round:s.round,p_pick:index}))
    b.disabled=s.answered
    body.append(b)
   })

  }
  body.append(button(t('Fermer le duel','Close duel','إغلاق التحدي'),()=>{if(!busy){room='';view='';finished=false;lastRound=0;lobby();details.querySelector('summary').focus()}}))
 }
 async function act(p_action,extra={}){
  if(closed||busy)return
  busy=true
  try{
   const response=await fetch(endpoint+'/rest/v1/rpc/tv_quiz',{method:'POST',cache:'no-store',signal:abort.signal,headers:{apikey:key,Authorization:'Bearer '+session.access_token,'Content-Type':'application/json'},body:JSON.stringify({p_action,p_room:room||null,...extra})})
   if(!response.ok)throw Error()
   const state=await response.json()
   if(closed)return
   room=state.id;status.textContent='';render(state)
  }catch{if(!closed)status.textContent=t('Action refusée ou indisponible','Action refused or unavailable','تعذر تنفيذ الطلب')}
  finally{busy=false}
 }
 lobby()
 const interval=setInterval(()=>{if(room&&!finished&&details.open&&!document.hidden)act('read')},1200)
 return ()=>{closed=true;abort.abort();clearInterval(interval);details.remove()}
}