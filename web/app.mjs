import {notice} from './notice.mjs'
import {participate} from './guest.mjs'
let session,detach
import {endpoint,key} from './config.mjs'
import {select} from './catalog.mjs'
const $=s=>document.querySelector(s),video=$('video'),form=$('form'),search=$('[type=search]')
let rows=[],kind='',playing=null
function stop(){detach?.();detach=null;video.pause();video.removeAttribute('src');video.load();video.hidden=true;playing=null}
function showNotice(){
 const root=document.createElement('div')
 $('header').replaceChildren(root)
 if(session)notice(root,session,$('select').selectedIndex).catch(()=>{})
}
function draw(){
 const i=$('select').selectedIndex
 document.documentElement.lang=['fr','en','ar'][i]
 document.documentElement.dir=i===2?'rtl':'ltr'
 const words=[['Connexion','Mot de passe','Recherche','Accueil','Replay','TV','Radio','Déconnexion'],['Sign in','Password','Search','Home','Replay','TV','Radio','Sign out'],['دخول','كلمة المرور','بحث','الرئيسية','إعادة','تلفاز','راديو','خروج']][i]
 form.querySelector('button').textContent=words[0];form.elements[1].placeholder=words[1];search.placeholder=words[2]
 $('nav').replaceChildren(...words.slice(3).map((name,n)=>{
 const b=document.createElement('button');b.textContent=name
 b.ariaPressed=String(['','replay','tv','radio'][n]===kind)
 b.onclick=()=>{stop();kind=['','replay','tv','radio',''][n];search.value=''
 if(n===4){session=null;showNotice();rows=[];form.hidden=false;$('main').hidden=true}draw()};return b}))
 const items=select(rows,kind,search.value,Date.now())
 $('section').replaceChildren(...items.map(p=>{
 const b=document.createElement('button');b.textContent=p.name
 b.onclick=()=>{if(Date.parse(p.valid_until)<=Date.now())return;stop();playing=p;if(p.kind==='tv'&&p.stage_open)detach=participate($('aside'),p.id,session,i);video.src=p.url;video.hidden=false;video.play().catch(()=>{$('p').textContent=['Lecture impossible','Playback failed','تعذر التشغيل'][i]})};return b}))
 if(!form.hidden)return
 $('p').textContent=items.length?'':['Aucun résultat','No results','لا نتائج'][i]
}
form.onsubmit=async e=>{
 e.preventDefault()
 const i=$('select').selectedIndex
 if(!endpoint.startsWith('https://')||!key){$('p').textContent=['Service non configuré','Service not configured','الخدمة غير مهيأة'][i];return}
 form.querySelector('button').disabled=true
 try{
 const auth=await fetch(endpoint+'/auth/v1/token?grant_type=password',{method:'POST',headers:{apikey:key,'Content-Type':'application/json'},body:JSON.stringify({email:form.elements[0].value,password:form.elements[1].value})})
 if(!auth.ok)throw Error()
 session=await auth.json();const {access_token}=session
 const res=await fetch(endpoint+'/rest/v1/tv_catalog?select=id,stage_open,name,url,kind,valid_until',{cache:'no-store',headers:{apikey:key,Authorization:'Bearer '+access_token}})
 if(!res.ok)throw Error()
 rows=await res.json();form.reset();form.hidden=true;$('main').hidden=false;draw();showNotice()
 }catch{$('p').textContent=['Connexion impossible','Connection failed','تعذر الاتصال'][i]}
 finally{form.querySelector('button').disabled=false}
}
$('select').onchange=()=>{draw();showNotice()};search.oninput=draw
setInterval(()=>{if(playing&&Date.parse(playing.valid_until)<=Date.now()){stop();draw()}},500)
draw()
if('serviceWorker' in navigator)navigator.serviceWorker.register('./sw.js')