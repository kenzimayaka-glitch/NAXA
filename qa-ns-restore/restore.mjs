import {strict as assert} from "node:assert";
import {randomUUID,createHash} from "node:crypto";
import {readFileSync} from "node:fs";
const base=process.env.API_URL, admin=process.env.SERVICE_ROLE_KEY, anon=process.env.ANON_KEY;
assert.equal(base,"http://127.0.0.1:54321");
assert(admin && anon && admin!==anon);
const sha=data=>createHash("sha256").update(data).digest("hex");
const raw=readFileSync(new URL("sample.json",import.meta.url));
assert.equal(sha(raw),"cefb489de93718c5994783dd46a2df6ec5ad580ec2d3f17621922907cfe14203");
const data=JSON.parse(raw);
const expected=["dce655b2404873e342074a5267795dbb42d49c3066b094c6be4f29aa14655258","aa635f1ee60d5f97966e4070f029cd073431265228945f7c594b912cf4bf9dce"];
assert.equal(data.length,2);
async function call(path,who=admin,body,method=body?'POST':'GET',deny=false){
  const headers={apikey:who===admin?admin:anon,Authorization:'Bearer '+who,'Content-Type':Buffer.isBuffer(body)?'image/png':'application/json'};
  const res=await fetch(base+path,{method,headers,body:Buffer.isBuffer(body)?body:JSON.stringify(body)});
  if(deny){assert([400,401,403,404].includes(res.status),'unexpected access '+res.status); return;}
  if(!res.ok)throw Error(method+' '+path.split('?')[0]+' failed '+res.status);
  if(path.startsWith('/storage/')&&method==='GET')return Buffer.from(await res.arrayBuffer());
  const val=await res.text();
  return val?JSON.parse(val):null;
}
const put=(t,row)=>call('/rest/v1/'+t,admin,row);
const count=async (t,n)=>assert.equal((await call('/rest/v1/'+t+'?select=id')).length,n);
for(const t of ['ns_accounts','ns_sites','ns_member_scopes','ns_organizations','ns_members','ns_devices'])await count(t,0);
console.log('PASS empty isolated database');
const users=[];
for(const [i,{site,scope,path,image}] of data.entries()){
  assert.equal(scope.org_id,site.org_id);assert.equal(scope.scope_id,site.org_id);
  assert.equal(scope.scope_type,'organization');assert(scope.can_read&&scope.can_operate&&scope.can_manage);
  assert.equal(path,site.org_id+'/'+scope.member_id+'/avatar.png');
  const email='qa-'+randomUUID()+'@example.invalid',password='Qa1!'+randomUUID();
  const u=await call('/auth/v1/admin/users',admin,{email,password,email_confirm:true,app_metadata:{app_code:'naxa-services'}});
  const acct=randomUUID();
  await put('ns_organizations',{id:site.org_id,display_name:'QA '+i,business_mode:'solo',status:'active'});
  await put('ns_sites',site);
  await put('ns_accounts',{id:acct,auth_user_id:u.id,auth_alias:email,login_id:'NS-TEST0'+i,status:'active',password_change_required:false});
  await put('ns_members',{id:scope.member_id,org_id:site.org_id,account_id:acct,role_code:'promoter',display_name:'QA',status:'active'});
  await put('ns_member_scopes',scope);
  const auth=await call('/auth/v1/token?grant_type=password',anon,{email,password});
  const sid=JSON.parse(Buffer.from(auth.access_token.split('.')[1],'base64url')).session_id;
  assert(sid && auth.user.id===u.id);
  await put('ns_devices',{account_id:acct,installation_id:randomUUID(),platform:'android',refresh_token_hash:sha(auth.refresh_token),session_id:sid});
  const file='/storage/v1/object/ns-profile-photos/'+path;
  const bytes=Buffer.from(image,'base64');assert.equal(sha(bytes),expected[i]);
  await call(file,auth.access_token,bytes);
  users.push({file,token:auth.access_token,acct});
}
for(const t of ['ns_accounts','ns_sites','ns_member_scopes','ns_organizations','ns_members','ns_devices'])await count(t,2);
for(const [i,{file,token,acct}] of users.entries()){
  const {site,scope}=data[i];
  const own=await call('/rest/v1/ns_sites?select=id,org_id,code,name,status',token);
  assert.deepEqual(own,[site]);
  const rights=await call('/rest/v1/ns_member_scopes?select='+Object.keys(scope).join(',')+'&member_id=eq.'+scope.member_id);
  assert.deepEqual(rights,[scope]);
  const image=await call(file,token);
  assert.equal(sha(image),expected[i]);
  await call(file,users[1-i].token,undefined,'GET',true);
  await call(file,anon,undefined,'GET',true);
  console.log('PASS site + exact ACL + file',i,sha(image),'foreign and anon reads denied');
}
await call('/rest/v1/ns_devices?account_id=eq.'+users[0].acct,admin,{revoked_at:new Date().toISOString()},'PATCH');
await call(users[0].file,users[0].token,undefined,'GET',true);
assert.equal(sha(await call(users[1].file,users[1].token)),expected[1]);
console.log('PASS isolated revocation, 2 sites 2 scopes 2 images restored, no source identity reused');
