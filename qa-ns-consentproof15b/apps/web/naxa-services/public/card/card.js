const el=id=>document.getElementById(id)
const invite=location.hash.slice(1)
const texts={
fr:['Adhérer sans compte','J’accepte les conditions de cette carte.','Rappels sur la carte uniquement (facultatif)','Aucun nom ni téléphone. Carte accessible dans ce navigateur grâce à un cookie privé valable 30 jours. Le scan seul ne donne aucun point.','Actualiser','Retirer les rappels','Quitter le programme','La carte sera désactivée. Le journal des opérations est conservé.','Confirmer le retrait','Annuler','Réessayer','Carte désactivée','Carte indisponible. Vérifiez votre connexion ou le QR.','Historique récent','Crédit','Correction','Avantage utilisé','disponibles','utilisés','à régulariser','points','visites','dépenses','Objectif','jours','Version','Rappels retirés','Carte client','Carte actualisée'],
en:['Join without an account','I accept the terms of this card.','Card reminders only (optional)','No name or phone. A private cookie keeps your card accessible in this browser for 30 days. Scanning alone earns no points.','Refresh','Stop reminders','Leave program','The card will be deactivated. The transaction log is retained.','Confirm withdrawal','Cancel','Retry','Card closed','Card unavailable. Check your connection or QR code.','Recent activity','Credit','Correction','Reward used','available','used','to review','points','visits','spend','Goal','days','Version','Reminders stopped','Member card','Card updated'],
ar:['انضم دون حساب','أوافق على شروط البطاقة.','تذكيرات البطاقة فقط (اختياري)','لا حاجة للاسم أو الهاتف. تظل البطاقة متاحة في هذا المتصفح بملف تعريف ارتباط خاص لمدة 30 يومًا. المسح وحده لا يمنح نقاطًا.','تحديث','إيقاف التذكيرات','إلغاء العضوية','سيتم إلغاء البطاقة والاحتفاظ بسجل العمليات.','تأكيد الإلغاء','رجوع','إعادة المحاولة','البطاقة غير نشطة','البطاقة غير متاحة. تحقق من الاتصال أو الرمز.','آخر العمليات','إضافة','تصحيح','مكافأة مستخدمة','متاحة','مستخدمة','للمراجعة','نقاط','زيارات','مشتريات','الهدف','يوم','النسخة','تم إيقاف التذكيرات','بطاقة العميل','تم التحديث'],
ff:['Naatu tawa alaa konte','Mi jaɓii sarɗiiji kartal ngal.','Siftinol e kartal tan (suɓaade)','Alaa innde walla telefon. Cookie mooftata kartal e wanngorde ndee balɗe 30. QR tan ɓeydataa puwan.','Hesɗitin','Dartin siftinol','Yaltu','Kartal dartoto. Jaŋtol golle mooftete.','Tabbitin','Rutto','Fuɗɗito','Kartal dartii','Ƴeew seŋorde walla QR.','Jaŋtol','Ɓeyditol','Feewnitol','Njariñ huutoraama','woodi','huutoraama','ƴeew','puwan','garugol','ceede','Faandaare','balɗe','Yamre','Siftinol dartii','Kartal','Hesɗitinaama']}
let data=null,busy=false,msg='',error=false
try{const lang=localStorage.getItem('ns-card-lang');if(Object.hasOwn(texts,lang))el('lang').value=lang}catch{}
function draw(){
 const lang=el('lang').value,t=texts[lang],d=data
 document.documentElement.lang=lang;document.documentElement.dir=lang==='ar'?'rtl':'ltr'
 ;['join','accept','reminder','note','refresh','stop','leave','warning','yes','no','retry'].forEach((id,i)=>el(id).textContent=t[i])
 el('status').textContent=error?t[12]:d?.closed?t[11]:msg?t[msg]:''
 el('status').classList.toggle('error',error);el('retry').hidden=!error
 el('create').hidden=!d||d.closed||!!d.card||d.withdrawalOnly
 el('manage').hidden=!d?.card&&!d?.withdrawalOnly
 const labels={
 fr:['Autoriser uniquement cette opération nominative pour la fidélité. Vérifiez votre reçu.','Numéro de reçu','Total en XAF','Autoriser cette opération','Refuser'],
 en:['Allow this named transaction only for loyalty. Check your receipt.','Receipt number','Total in XAF','Allow this transaction','Decline'],
 ar:['السماح بربط هذه العملية الاسمية فقط بالولاء. راجع الإيصال.','رقم الإيصال','المجموع بالفرنك','السماح بهذه العملية','رفض'],
 ff:['Jaɓ golle ɗee tan e kartal. Ƴeew seedamfaagu maa.','Tonngoode seedamfaagu','Fof XAF','Jaɓ golle ɗee','Sala']
 }[lang]
 ;['why','ref','total','approve','decline'].forEach((id,i)=>el(id).textContent=labels[i])
 el('approval').hidden=!d?.pending
 el('account').hidden=!d?.card
 el('historyTitle').hidden=el('history').hidden=!d?.card
 el('stop').hidden=!d?.reminders
 if(d?.withdrawalOnly)el('status').textContent=({fr:'Carte suspendue. Vous pouvez encore retirer vos choix.',en:'Card suspended. You can still withdraw.',ar:'البطاقة موقوفة. ما زال بإمكانك إلغاء الموافقة.',ff:'Kartal dartii. Aɗa waawi yaltude.'})[lang]
 el('join').disabled=busy||!el('agree').checked
 if(!d)return
 el('brand').textContent=d.brand;el('site').textContent=d.site;el('program').textContent=d.program
 const metric=t[{points:20,visits:21,spend:22}[d.metric]]
 el('terms').textContent=t[23]+' · '+d.target+' '+metric+(d.metric==='points'?' · 1 / '+d.unit+' XAF':'')+(d.days?' · '+d.days+' '+t[24]:'')+' · '+t[25]+' '+d.revision
 el('benefit').textContent=d.benefit
 if(!d.card){el('qr').removeAttribute('src');el('code').textContent='';el('history').replaceChildren();return}
 el('qr').src=d.qr;el('qr').alt=t[27]+' QR';el('code').textContent=d.card
 el('balance').textContent=d.cumulative+' '+metric
 el('progress').setAttribute('aria-label',t[23]);el('progress').value=Number(BigInt(d.cumulative)%BigInt(d.target))/Number(d.target)
 el('rewards').textContent=d.available+' '+t[17]+' · '+d.used+' '+t[18]+' · '+d.review+' '+t[19]
 el('historyTitle').textContent=t[13];el('stop').hidden=!d.reminders
 el('history').replaceChildren(...d.history.map(row=>{const li=document.createElement('li');li.textContent=new Date(row.stamp).toLocaleDateString(lang)+' · '+t[{earn:14,reverse:15,used:16}[row.kind]]+(row.kind==='used'?'':' · '+row.amount+' XAF');return li}))
}
async function call(action){
 if(busy)return
 busy=true;error=false;msg='';el('confirm').hidden=true
 for(const b of document.querySelectorAll('button,input'))b.disabled=true
 try{
  const r=await fetch('/api/services/card',{method:'POST',headers:{'content-type':'application/json'},redirect:'error',cache:'no-store',signal:AbortSignal.timeout(12000),body:JSON.stringify({app:'naxa-services',action,invite,...(action==='approve'?{request:data.pending,confirm:true,receipt:el('receipt').value.trim(),amount:el('amount').value.trim()}:action==='decline'?{request:data.pending}:{}),revision:data?.revision,accept:el('agree').checked,reminders:el('channel').checked})})
  if(!r.ok)throw Error()
  data=await r.json()
  msg=action==='stop'?26:data.card?28:''
 }catch{error=true;data=null}
 finally{el('receipt').value=el('amount').value='';busy=false;for(const b of document.querySelectorAll('button,input'))b.disabled=false;draw()}
}
el('lang').onchange=()=>{try{localStorage.setItem('ns-card-lang',el('lang').value)}catch{}draw()}
el('agree').onchange=draw
for(const action of ['join','refresh','stop','approve','decline'])el(action).onclick=()=>call(action)
el('retry').onclick=()=>{el('agree').checked=el('channel').checked=false;call('preview')}
el('leave').onclick=()=>{el('confirm').hidden=false;el('no').focus()}
el('no').onclick=()=>{el('confirm').hidden=true;el('leave').focus()}
el('yes').onclick=()=>call('leave')
window.onhashchange=()=>location.reload()
draw();call('preview')
