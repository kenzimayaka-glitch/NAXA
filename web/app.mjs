import {alerts} from './push.mjs'
import {mountCup} from './cup.mjs'
let closeCup
function drawCup(){
 closeCup?.()
 if(session&&!$('#cup').hidden)closeCup=mountCup($('#cup'),session,$('select').selectedIndex)
}
import {chat} from './chat.mjs'
let leaveChat
import {planner} from './planner.mjs'
let disposePlanner,mode='login',submitting=false
import {notice} from './notice.mjs'
import {participate} from './guest.mjs'
let session,detach
import {endpoint,key} from './config.mjs'
import {select,sameProgramme} from './catalog.mjs'
const $=s=>document.querySelector(s),video=$('video'),form=$('form'),search=$('[type=search]')
let rows=[],kind='',playing=null
let playbackEpoch=0,checking=false,accessLost=false
const policy=auth=>auth?.user?.app_metadata?.tv_policy
async function catalogue(auth){
 const controller=new AbortController()
 const timeout=setTimeout(()=>controller.abort(),6000)
 try{
  const res=await fetch(endpoint+'/rest/v1/tv_catalog?select=id,stage_open,name,url,kind,valid_until',
   {cache:'no-store',headers:{apikey:key,Authorization:'Bearer '+auth.access_token},signal:controller.signal})
  if(!res.ok)throw Error()
  const result=await res.json()
  if(!Array.isArray(result))throw Error()
  return result
 }finally{clearTimeout(timeout)}
}
// Re-read the authenticated account together with catalogue rights. A late
// response from a previous selection or account never updates this session.
async function refreshAccess(auth,stamp){
 const controller=new AbortController()
 const timeout=setTimeout(()=>controller.abort(),6000)
 try{
  const [items,profile]=await Promise.all([
   catalogue(auth),
   fetch(endpoint+'/auth/v1/user',{cache:'no-store',signal:controller.signal,
    headers:{apikey:key,Authorization:'Bearer '+auth.access_token}}).then(res=>{
      if(!res.ok)throw Error()
      return res.json()
    })
  ])
  if(session!==auth||stamp!==playbackEpoch)return false
  if(!auth.user?.id||profile?.id!==auth.user.id)throw Error()
  // Losing an existing policy cannot unlock the unclassified family feed.
  if(policy(auth)!==undefined&&profile.app_metadata?.tv_policy===undefined)throw Error()
  auth.user=profile
  rows=items
  accessLost=false
  return true
 }catch{
  if(session===auth&&stamp===playbackEpoch){
   stop()
   rows=[]
   accessLost=true
   draw()
   showGuide()
  }
  return false
 }finally{clearTimeout(timeout)}
}
function stop(){playbackEpoch++;leaveChat?.();leaveChat=null;detach?.();detach=null;video.pause();video.removeAttribute('src');video.load();video.hidden=true;playing=null}
function showNotice(){
 const root=document.createElement('div')
 const box=document.createElement('div')
 $('header').replaceChildren(box,root)
 if(session)alerts(box,session,$('select').selectedIndex).catch(()=>{})
 if(session)notice(root,session,$('select').selectedIndex).then(()=>{
  const details=root.querySelector('details')
  if(details&&location.hash==='#release'){details.open=true;details.scrollIntoView();history.replaceState(null,'',location.pathname)}
 }).catch(()=>{})
}
function draw(){
 const i=$('select').selectedIndex
 document.documentElement.lang=['fr','en','ar'][i]
 document.documentElement.dir=i===2?'rtl':'ltr'
 const t=(...labels)=>labels[i]
 $('select').setAttribute('aria-label',t('Langue','Language','اللغة'))
 form.elements[0].setAttribute('aria-label',t('Adresse e-mail','Email address','البريد الإلكتروني'))
 const login=mode==='login',recover=mode==='recover',verify=mode==='verify'
 const signup=mode==='signup'
 const pw=form.elements[1],code=$('#code')
 pw.hidden=recover;pw.required=!recover;pw.autocomplete=login?'current-password':'new-password'
 pw.setAttribute('aria-label',verify?t('Nouveau mot de passe','New password','كلمة المرور الجديدة'):t('Mot de passe','Password','كلمة المرور'))
 code.setAttribute('aria-label',t('Code reçu','Email code','الرمز'))
 search.setAttribute('aria-label',t('Recherche','Search','بحث'))
 code.hidden=!verify;code.required=verify
 code.placeholder=t('Code reçu','Email code','الرمز')
 $('#signup').hidden=!login
 $('#signup').textContent=t('Créer un compte','Create account','إنشاء حساب')
 $('#recover').hidden=!login
 $('#recover').textContent=t('Mot de passe oublié','Forgot password','نسيت كلمة المرور')
 $('#back').hidden=login
 $('#back').textContent=t('Retour','Back','رجوع')
 $('#guide').textContent=t('Guide et agenda','Guide and schedule','الدليل والجدول')
 $('#tag').textContent=t('Le divertissement sans frontières.','Entertainment without borders.','ترفيه بلا حدود')
 $('#tag').hidden=form.hidden
 const words=[['Connexion','Mot de passe','Recherche','Accueil','Replay','TV','Radio','Déconnexion'],['Sign in','Password','Search','Home','Replay','TV','Radio','Sign out'],['دخول','كلمة المرور','بحث','الرئيسية','إعادة','تلفاز','راديو','خروج']][i]
 form.querySelector('button').textContent=login?words[0]:signup?$('#signup').textContent:recover?t('Envoyer le code','Send code','إرسال الرمز'):t('Valider','Confirm','تأكيد');form.elements[1].placeholder=verify?t('Nouveau mot de passe','New password','كلمة المرور الجديدة'):words[1];search.placeholder=words[2]
 $('nav').replaceChildren(...words.slice(3).map((name,n)=>{
 const b=document.createElement('button');b.textContent=name
 b.ariaPressed=String(['','replay','tv','radio'][n]===kind)
 b.onclick=()=>{stop();kind=['','replay','tv','radio',''][n];search.value=''
 if(n===4){closeCup?.();$("#cup").hidden=true;disposePlanner?.();$('#planning').hidden=true;fetch(endpoint+'/auth/v1/logout?scope=local',{method:'POST',headers:{apikey:key,Authorization:'Bearer '+session.access_token}}).catch(()=>{});session=null;accessLost=false;visibleIds="";showNotice();rows=[];form.hidden=false;$('main').hidden=true}draw()};return b}))
 const items=select(rows,kind,search.value,Date.now(),policy(session))
 $('section').replaceChildren(...items.map(p=>{
 const b=document.createElement('button');b.textContent=p.name
 b.onclick=async()=>{
  stop()
  const auth=session,stamp=playbackEpoch
  if(!auth)return
  if(!await refreshAccess(auth,stamp)||session!==auth||stamp!==playbackEpoch)return
  const verified=sameProgramme(p,rows,Date.now(),policy(auth))
  draw()
  showGuide()
  if(!verified){$('p').textContent=t('Accès non confirmé','Access unconfirmed','لم يتم تأكيد الوصول');return}
  p=verified;playing=p
  if(p.kind==='tv'&&p.stage_open){
  detach=participate($('aside'),p.id,session,i)
  const auth=session
  leaveChat=chat($('#chat'),p.id,async(name,body)=>{
   const res=await fetch(endpoint+'/rest/v1/rpc/tv_chat',{method:'POST',cache:'no-store',headers:{apikey:key,Authorization:'Bearer '+auth.access_token,'Content-Type':'application/json'},body:JSON.stringify(body)})
   if(!res.ok)throw Error()
   return res.json()
  },i)
 }video.src=p.url;video.hidden=false;video.play().catch(()=>{$('p').textContent=['Lecture impossible','Playback failed','تعذر التشغيل'][i]})};return b}))
 if(accessLost&&session){
  $('p').textContent=t('Accès non confirmé','Access unconfirmed','لم يتم تأكيد الوصول')
  const retry=document.createElement('button')
  retry.textContent=t('Revérifier mes accès','Check access again','إعادة التحقق من الوصول')
  retry.onclick=async()=>{
   retry.disabled=true
   stop()
   if(await refreshAccess(session,playbackEpoch)){draw();showGuide()}
  }
  $('section').append(retry)
  return
 }
 if(!form.hidden)return
 $('p').textContent=items.length?'':['Aucun résultat','No results','لا نتائج'][i]
}
function change(modeNext){
 if(submitting)return
 mode=modeNext;form.elements[1].value='';$('#code').value='';$('p').textContent='';draw()
}
$('#signup').onclick=()=>change('signup')
$('#recover').onclick=()=>change('recover')
$('#back').onclick=()=>change('login')
function showGuide(){
 disposePlanner?.()
 if(!session||accessLost||$('#planning').hidden)return
 const auth=session
 async function recheck(){
  const stamp=playbackEpoch
  if(auth!==session||checking||accessLost)throw Error()
  checking=true
  try{
   if(!await refreshAccess(auth,stamp)||session!==auth||stamp!==playbackEpoch)throw Error()
   const limits=policy(auth)
   if(playing&&!sameProgramme(playing,rows,Date.now(),limits))stop()
   draw()
   return select(rows,'','',Date.now(),limits)
  }finally{checking=false}
 }
 disposePlanner=planner($('#planning'),auth,$('select').selectedIndex,select(rows,'','',Date.now(),policy(auth)),recheck)
}
$('#play').onclick=()=>{$('#cup').hidden=!$('#cup').hidden;drawCup()}
$('#guide').onclick=()=>{$('#planning').hidden=!$('#planning').hidden;showGuide()}
form.onsubmit=async e=>{
 e.preventDefault()
 const i=$('select').selectedIndex
 if(!endpoint.startsWith('https://')||!key){$('p').textContent=['Service non configuré','Service not configured','الخدمة غير مهيأة'][i];return}
 if(submitting)return
 submitting=true
 form.querySelector('button').disabled=true
 try{
 const email=form.elements[0].value.trim(),password=form.elements[1].value
 async function authRequest(path,data,access){
  const response=await fetch(endpoint+'/auth/v1/'+path,{method:access?'PUT':'POST',headers:{apikey:key,'Content-Type':'application/json',...(access?{Authorization:'Bearer '+access}:{})},body:JSON.stringify(data)})
  if(!response.ok)throw Error()
  const text=await response.text()
  return text?JSON.parse(text):{}
 }
 const verified=mode==='verify'
 const result=mode==='recover'?await authRequest('recover',{email}):verified?await authRequest('verify',{email,type:'recovery',token:$('#code').value.trim()}):await authRequest(mode==='signup'?'signup':'token?grant_type=password',{email,password})
 if(mode==='recover'||(mode==='signup'&&!result.access_token)){
  mode=mode==='recover'?'verify':'login'
  form.elements[1].value='';draw()
  $('p').textContent=['Consultez votre messagerie','Check your email','تحقق من بريدك'][i]
  return
 }
 if(!result.access_token)throw Error()
 if(verified)await authRequest('user',{password},result.access_token)
 rows=await catalogue(result);session=result;mode="login";form.reset();form.hidden=true;$('main').hidden=false;draw();showNotice()
 }catch{$('p').textContent=['Connexion impossible','Connection failed','تعذر الاتصال'][i]}
 finally{submitting=false;form.querySelector('button').disabled=false}
}
$('select').onchange=()=>{draw();showNotice();showGuide();drawCup()};search.oninput=draw
let visibleIds=''
setInterval(()=>{
 if(!session)return
 const now=Date.now(),limits=policy(session)
 if(playing&&!sameProgramme(playing,rows,now,limits)){stop();draw()}
 const visible=JSON.stringify(select(rows,'','',now,limits).map(p=>p.id))
 if(visible!==visibleIds){
  if(visibleIds){draw();showGuide()}
  visibleIds=visible
 }
},500)
setInterval(async()=>{
 if(checking||!session||accessLost||(!playing&&$('#planning').hidden))return
 checking=true
 const auth=session,stamp=playbackEpoch
 try{
  const before=JSON.stringify([select(rows,'','',Date.now(),policy(auth)),policy(auth)])
  if(!await refreshAccess(auth,stamp)||session!==auth||stamp!==playbackEpoch)return
  if(playing){
   const verified=sameProgramme(playing,rows,Date.now(),policy(auth))
   if(!verified)stop()
   else playing=verified
  }
  draw()
  if(before!==JSON.stringify([select(rows,'','',Date.now(),policy(auth)),policy(auth)]))showGuide()
 }finally{checking=false}
},15000)
draw()
if('serviceWorker' in navigator){
 navigator.serviceWorker.addEventListener('message',e=>{if(e.data==='release'){location.hash='release';showNotice()}})
 navigator.serviceWorker.register('./sw.js')
}