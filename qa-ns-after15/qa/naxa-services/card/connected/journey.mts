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
const edge=cardHandler({url:SUPABASE_URL,anon:ANON_KEY,service:SERVICE_ROLE_KEY,qr:async value=>'lab:'+value,send:async(url,init)=>{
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
const {revision}=await web('preview')
await web('join',{revision,accept:false,reminders:true},403)
const {card,qr}=await web('join',{revision,accept:true,reminders:true})
assert.equal(qr,'lab:NSC1:'+card)
assert.equal(sql('select count(*) from ns_customers'),'0')
assert.equal((await staff(1,'read',{card})).cumulative,'0')
const credit={card,kind:'sale',source:sale,confirm:true}
await staff(0,'earn',{...credit,site:id()},403)
for(let i=0;i<2;i++)assert.equal((await staff(0,'earn',credit)).available,'1')
assert.equal((await staff(1,'read',{card})).history.length,1)
const use={card,confirm:true,request:id(),cycle:'1'}
for(let i=0;i<2;i++)assert.equal((await staff(1,'redeem',use)).used,'1')
// Same authenticated member, same request across devices: return the receipt exactly once.
assert.equal((await staff(0,'redeem',use)).used,'1')
await staff(0,'redeem',{...use,request:id()},403)
assert.equal(sql('select count(*) from ns_card_private.use_log'),'1')
sql("update public.ns_payments set status='refunded'".replace('update',"set lab.uid='"+uid+"';set lab.session='"+a+"';update"))
const balance=await web('refresh')
assert.equal(balance.review,'1');assert.equal(balance.cumulative,'0')
assert.deepEqual(balance.history.map(x=>x.kind),['reverse','used','earn'])
console.log('PASS Pages -> Edge -> SQL, 0 CRM, scan 0, sale A, use B, replay, refund, history')
for(const [table,deny,restore] of [['paid','enabled=false','enabled=true'],['ns_members',"role_code='cashier'","role_code='promoter'"],['ns_sites',"status='suspended'","status='active'"]]){
 sql('update '+table+' set '+deny)
 assert.deepEqual(await sess(0),[])
 await staff(0,'read',{card},403)
 sql('update '+table+' set '+restore)
}
sql("update ns_devices set revoked_at=now() where installation_id='A'")
await staff(0,'read',{card},403)
assert.equal((await staff(1,'read',{card})).review,'1')
sql('update ns_card_private.invite set active=false')
for(let i=0;i<2;i++)assert.equal((await web('stop')).reminders,false)
for(let i=0;i<2;i++)assert.equal((await web('leave')).closed,true)
assert.equal(sql("select count(*) from ns_card_private.choice where not granted"),'2')
assert.equal(sql("select has_function_privilege('anon','public.ns_cards_staff_v1(uuid,jsonb)','execute') or has_function_privilege('authenticated','public.ns_cards_holder_v1(uuid,text,jsonb)','execute')"),'f')
console.log('PASS unpaid / cashier / suspended / revoked / unauthorized SQL denied, opt-out on suspension idempotent')
