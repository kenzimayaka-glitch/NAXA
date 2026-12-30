const activation={identifier:ident,activation_code:raw,new_password:personal,personal_login:'atelier.test'}
const request=new Request('https://invalid.invalid')
assert.equal((await activatePromoter(activation,request)).status,200)
assert.equal((await activatePromoter(activation,request)).status,400)
assert.ok(consumed&&updated&&await nativeLogin(activation.personal_login)===ident)
console.log('PASS exact My NAXA issue functions -> Services activation and alias; isolated identity ports, replay denied')
sql(`insert into auth.users values('${uid}');
insert into ns_accounts(id,auth_user_id,login_id,auth_alias,password_change_required) values('${acct}','${uid}','${ident}','test',false);
insert into ns_organizations(id,display_name,business_mode) values('${org}','QA','solo');
insert into ns_members(id,org_id,account_id,display_name,role_code) values('${member}','${org}','${acct}','QA','promoter');
insert into ns_sites(id,org_id,code,name) values('${site}','${org}','S','Nord');
insert into ns_member_scopes(org_id,member_id,scope_type,scope_id,can_operate,can_manage) values('${org}','${member}','organization','${org}',true,true);
insert into ns_devices(id,account_id,installation_id,platform,session_id) values('${dev}','${acct}','A','android','${a}'),('${other}','${acct}','B','android','${b}');
insert into ns_loyalty_programs values('${program}','${org}',true);
insert into paid values('${org}',true);
insert into ns_card_private.invite(token,org,site,program,brand,location,label,metric,unit_xaf,target,days,revision,benefit,code,enabled_until)
 values('${invite}','${org}','${site}','${program}','QA','Nord','Carte','points',100,10,0,1,'Test','points',now()+interval '1 day');
insert into ns_sales(id,org_id,site_id,sale_number,subtotal_xaf,total_xaf,created_by) values('${sale}','${org}','${site}','Q',1000,1000,'${member}');
insert into ns_payments(id,org_id,site_id,sale_id,payment_method,amount_xaf,status,confirmed_at,idempotency_key)
 values('${payment}','${org}','${site}','${sale}','cash',1000,'confirmed',now(),gen_random_uuid());`)
const sess=async(i,change=false)=>(await sessionPayload({access_token:access[i]},{id:acct,status:'active',password_change_required:change})).account.connected_card_programs
for(const i of [0,1])assert.deepEqual(await sess(i),[{site,program,code:'points'}])
assert.deepEqual(await sess(0,true),[])
console.log('PASS sessionPayload -> authenticated grants for two devices, none on mandatory change')
const env={NS_CARDS_URL:SUPABASE_URL+'/functions/v1/naxa-services-cards',NS_CARDS_ANON_KEY:ANON_KEY}
const edge=cardHandler({url:SUPABASE_URL,anon:ANON_KEY,service:SERVICE_ROLE_KEY,qr:(value,options)=>QR.toDataURL(value,options),send:async(url,init)=>{
 const name=url.split('/').at(-1)
 if(!['ns_cards_holder_v1','ns_cards_staff_v1'].includes(name))throw Error()
 try{return Response.json(invoke(name,JSON.parse(init.body),init.headers.Authorization))}
 catch(e){if(!/permission|privilege|no rows|unauthorized|invalid_parameter_value/.test(e.message))console.log(e.message.slice(0,110));return new Response('',{status:403})}
}})
globalThis.fetch=async(url,init)=>{assert.equal(String(url),env.NS_CARDS_URL);return edge(new Request(url,init))}
let cookie=''
async function web(action,extra={},status=200){
 const body=JSON.stringify({app,invite,action,...extra})
 const r=await onRequestPost({env,request:new Request(origin+'/api/services/card',{method:'POST',headers:{origin,cookie,'content-type':'application/json','content-length':String(body.length)},body})})
 assert.equal(r.status,status,action+' '+r.status)
 if(r.headers.has('set-cookie'))cookie=r.headers.get('set-cookie').split(';')[0]
 return r.json()
}
async function staff(i,action,extra={},status=200){
 const r=await edge(new Request(env.NS_CARDS_URL,{method:'POST',headers:{'content-type':'application/json',authorization:'Bearer '+access[i]},body:JSON.stringify({app,org,site,program,action,...extra})}))
 assert.equal(r.status,status,action+' '+r.status)
 return r.json()
}
assert.equal((await staff(0,'poster')).url,origin+'/card/#'+invite)
import {chromium} from 'playwright-core'
import QR from 'qrcode'
import {readFileSync} from 'node:fs'
const browser=await chromium.launch({executablePath:process.env.CHROME,headless:true,args:['--disable-background-networking','--host-resolver-rules=MAP * ~NOTFOUND']})
try{
 const ctx=await browser.newContext({viewport:{width:320,height:640},serviceWorkers:'block',reducedMotion:'reduce'})
 const page=await ctx.newPage()
 page.setDefaultTimeout(6500)
 const errors=[]
 page.on('pageerror',err=>{errors.push(err.name);console.log('CARD_PAGE_error_1')})
 let unavailable=true
 await ctx.route('**/*',async route=>{
   const req=route.request(),url=new URL(req.url())
   if(url.origin!==origin)return route.abort()
   const file={'/card/':'index.html','/card/card.css':'card.css','/card/card.js':'card.js'}[url.pathname]
   if(file)return route.fulfill({contentType:({'index.html':'text/html','card.css':'text/css','card.js':'text/javascript'})[file]+'; charset=utf-8',body:readFileSync(process.env.GITHUB_WORKSPACE+'/qa-ns-web15b/'+file)})
   if(url.pathname!='/api/services/card'||req.method()!=='POST')return route.abort()
   if(unavailable){unavailable=false;return route.fulfill({status:503,body:'{}'})}
   const headers=await req.allHeaders()
   const raw=req.postData()
   console.log('CARD_PAGE_origin_'+Number(headers.origin===origin))
   console.log('CARD_PAGE_length_'+Number('content-length' in headers))
   console.log('CARD_PAGE_cookie_'+Number(Boolean(headers.cookie)))
   // Chromium intercept precedes HTTP framing. The transport calculates the byte length.
   if (!('content-length' in headers)) headers['content-length']=String(req.postDataBuffer().length)
   const r=await onRequestPost({env,request:new Request(req.url(),{method:'POST',headers,body:raw})})
   console.log('CARD_PAGE_'+JSON.parse(raw).action+'_'+r.status)
   return route.fulfill({status:r.status,headers:Object.fromEntries(r.headers),body:await r.text()})
 })
 const el=k=>page.locator('#'+k)
 await page.goto(origin+'/card/#'+invite)
 await el('retry').click()
 await el('agree').waitFor()
 assert(await el('join').isDisabled())
 await el('agree').check()
 await el('channel').check()
 await el('join').click()
 await el('code').waitFor()
 const card=await el('code').textContent()
 assert.equal(card.length,36)
 await page.waitForFunction(()=>document.querySelector('#qr').naturalWidth===320)
 assert.equal(await page.evaluate(()=>document.cookie),'')
 assert((await ctx.cookies()).some(c=>c.httpOnly&&c.secure&&c.name==='__Host-nsCard'))
 assert.equal(sql('select count(*) from ns_customers'),'0')
 console.log('PASS browser retry opt-in private cookie and QR')
 for(const lang of ['fr','en','ar','ff']){
   await el('lang').selectOption(lang)
   await page.emulateMedia({colorScheme:lang==='ar'?'dark':'light'})
   await page.reload()
   await el('code').waitFor()
   assert.equal(await el('code').textContent(),card)
   assert.equal(await page.locator('html').getAttribute('lang'),lang)
   assert.equal(await page.locator('html').getAttribute('dir'),lang==='ar'?'rtl':'ltr')
   assert(await page.evaluate(()=>document.documentElement.scrollWidth<=innerWidth && getComputedStyle(document.querySelector('#account')).animationName==='none'))
   console.log('PASS mobile 320 '+lang)
 }
 await el('lang').selectOption('ar')
 await staff(0,'earn',{card,kind:'sale',source:sale,confirm:true})
 await el('refresh').click()
 await page.waitForFunction(()=>document.querySelectorAll('#history li').length===1)
 await staff(1,'redeem',{card,confirm:true,request:id(),cycle:'1'})
 sql("set lab.uid='"+uid+"';set lab.session='"+a+"';update ns_payments set status='refunded'")
 await el('refresh').click()
 await page.waitForFunction(()=>document.querySelectorAll('#history li').length===3)
 assert((await el('balance').textContent()).startsWith('0 '))
 await el('stop').click()
 await el('stop').waitFor({state:'hidden'})
 await el('leave').click()
 await el('no').click()
 assert(await el('code').isVisible())
 await el('leave').click()
 await el('yes').click()
 await el('account').waitFor({state:'hidden'})
 assert.equal(sql('select count(*) from ns_card_private.pass where revoked is not null'),'1')
 assert.equal(await el('code').textContent(),'')
 assert.deepEqual(errors,[])
 console.log('PASS web RTL refund history opt-out cancel and withdrawal')
}finally{await browser.close()}
