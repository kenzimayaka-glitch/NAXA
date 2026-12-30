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

const earn={kind:'sale',source:sale,card,confirm:true}
assert.equal((await staff(0,'earn',earn)).pendingApproval,true)
const challenge=(await web('refresh')).pending
const proof={request:challenge,confirm:true,amount:'1000',receipt:'Q'}
const save=cookie
cookie=''
await web('preview')
await web('join',{revision,accept:true,reminders:false})
await web('approve',proof,403)
cookie=save
await web('decline',{request:challenge})
await web('approve',proof,403)
await staff(1,'earn',earn,403)
console.log("PASS unrelated holder and refused request cannot approve or earn")
sql("update ns_card_private.authorization set expires=now()-interval '1 minute'")
assert.equal((await staff(0,'earn',earn)).pendingApproval,true)
const newer=(await web('refresh')).pending
assert.notEqual(challenge,newer)
await web('approve',proof,403)
sql("update ns_card_private.authorization set expires=now()-interval '1 minute'")
await web('approve',{...proof,request:newer},403)
assert.equal((await web('refresh')).pending,null)
assert.equal((await staff(0,'earn',earn)).pendingApproval,true)
const last=(await web('refresh')).pending
await web('approve',{...proof,request:last})
sql("update ns_devices set revoked_at=now() where installation_id='A'")
await staff(0,'earn',earn,403)
sql("update public.ns_payments set status='refunded' where sale_id is not null".replace("update","set lab.uid='"+uid+"'; set lab.session='"+b+"'; update"))
await staff(1,'earn',earn,403)
assert.equal(sql('select count(*) from ns_card_private.credit'),'0')
console.log("PASS expiration, request rotation, staff revocation, refunded before credit, 0 postings")
