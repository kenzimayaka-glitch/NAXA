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
assert.deepEqual(await sess(0),[{site,program,code:'points'}])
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

const {card}=await web('join',{revision,accept:true,reminders:false})
const customer=id(),order=id()
sql(`insert into ns_customers(id,org_id,site_id,display_name) values('${customer}','${org}','${site}','Test');
update ns_sales set customer_id='${customer}';
insert into ns_pressing_orders(id,org_id,site_id,customer_id,ticket_number,total_xaf,status) values('${order}','${org}','${site}','${customer}','D2',1000,'picked_up');
insert into ns_payments(org_id,site_id,pressing_order_id,payment_method,amount_xaf,status,confirmed_at,idempotency_key)
values('${org}','${site}','${order}','cash',1000,'confirmed',now(),gen_random_uuid());`)
for(const [kind,source,receipt,n] of [['sale',sale,'Q',1],['order',order,'D2',2]]){
 const credit={kind,source,confirm:true,card}
 assert.equal((await staff(0,'earn',credit)).pendingApproval,true)
 const request=(await web('refresh')).pending
 assert.ok(request)
 const ok={request,receipt,amount:'1000',confirm:true}
 await web('approve',{...ok,receipt:'x'},403)
 await web('approve',{...ok,amount:'999'},403)
 await web('approve',{...ok,confirm:false},403)
 await web('approve',{...ok,request:id()},403)
 assert.equal(sql('select count(*) from ns_card_private.credit'),String(n-1))
 await web('approve',ok)
 await web('approve',ok,403)
 assert.equal(sql('select count(*) from ns_card_private.credit'),String(n-1))
 for(let i of [0,1])assert.equal((await staff(i,'earn',credit)).available,String(n))
 console.log('PASS named',kind,'holder receipt amount explicit consent, no automatic credit, 2 terminals once')
}
sql("set lab.uid='"+uid+"';set lab.session='"+a+"';update public.ns_sales set status='voided';update public.ns_pressing_orders set status='cancelled'")
assert.equal((await web('refresh')).cumulative,'0')
assert.equal(sql("select count(*) from ns_card_private.correction"),'2')
sql("set lab.uid='"+uid+"';set lab.session='"+a+"';update public.ns_payments set status='refunded'")
assert.equal(sql("select count(*) from ns_card_private.correction"),'2')
assert.equal(sql("select sum(amount) from ns_card_private.correction"),'2000')
assert.equal((await web('refresh')).cumulative,'0')
console.log('PASS sale void, order cancelled then two refunds, exactly two corrections, zero balance')
