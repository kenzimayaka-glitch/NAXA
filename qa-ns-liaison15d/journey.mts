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
insert into ns_customers(id,org_id,site_id,display_name) values('${sale}','${org}','${site}','QA');
insert into ns_pressing_orders(id,org_id,site_id,customer_id,ticket_number,status,total_xaf)
 values('${payment}','${org}','${site}','${sale}','TEST','ready',2100);
insert into ns_payments(org_id,site_id,pressing_order_id,payment_method,amount_xaf,status,confirmed_at,idempotency_key)
 values('${org}','${site}','${payment}','cash',1500,'confirmed',now(),gen_random_uuid());`)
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
const {revision}=await web('preview')
const {card}=await web('join',{revision,accept:true,reminders:false})
const earn={kind:'order',source:payment,confirm:true,card}
const actor="set lab.uid='"+uid+"';set lab.session='"+a+"';"
sql("update ns_pressing_orders set status='picked_up'")
await staff(0,'earn',earn,403)
sql(`insert into ns_payments(id,org_id,site_id,pressing_order_id,payment_method,amount_xaf,status,confirmed_at,idempotency_key)
 values('${invite}','${org}','${site}','${payment}','cash',600,'confirmed',now(),gen_random_uuid())`)
await staff(0,'earn',{...earn,linked_customer:sale},403)
// Only a server-side fixture represents an already confirmed customer link. Never taken from the request.
sql("update ns_card_private.pass set linked_customer='"+sale+"';update ns_pressing_orders set status='ready'")
await staff(0,'earn',earn,403)
sql("update ns_pressing_orders set status='picked_up'")
const result=await staff(0,'earn',earn)
assert.equal(result.cumulative,'21')
assert.equal(result.available,'2')
sql(actor+"update ns_payments set status='refunded' where id='"+invite+"'")
assert.equal((await staff(1,'read',{card})).cumulative,'15')
sql(actor+"update ns_pressing_orders set status='cancelled'")
const out=await web('refresh')
assert.equal(out.cumulative,'0')
assert.equal(out.available,'0')
assert.equal(out.history.length,3)
assert.equal(sql("select sum(amount) from ns_card_private.correction"),'2100')
console.log('PASS picked-up dossier with prior link, untrusted link and wrong status denied, partial refund + cancellation bounded')
