// Reuses the production-shaped gateway, auth stack and role assertions from the existing Replay,
// with only local fixtures. The workflow always destroys the isolated stack.
import assert from 'node:assert/strict';
import {randomUUID,randomBytes} from 'node:crypto';
import {spawn} from 'node:child_process';

const base=process.env.SUPABASE_URL, anon=process.env.SUPABASE_ANON_KEY, admin=process.env.SUPABASE_SERVICE_ROLE_KEY;
assert.equal(base,'http://127.0.0.1:54321');
const gateway='http://127.0.0.1:8000';
let child;
const pause=ms=>new Promise(r=>setTimeout(r,ms));
async function stop(){if(child){const c=child;child=undefined;c.kill('SIGTERM');if(c.exitCode===null)await new Promise(r=>c.once('exit',r));}}
async function start(name){
  await stop();
  child=spawn('deno',['run','--allow-env','--allow-net=127.0.0.1:54321,0.0.0.0:8000,127.0.0.1:8000','supabase/functions/naxa-services-'+name+'/index.ts'],{stdio:['ignore','ignore','ignore']});
  for(let i=0;i<40;i++){try{const r=await fetch(gateway,{method:'OPTIONS'});if(r.ok)return;}catch{}if(child.exitCode!==null)break;await pause(250);}
  throw Error('GATEWAY_START_FAILED_'+name);
}
const headers=(token=admin,key=admin)=>({apikey:key,Authorization:'Bearer '+token,'Content-Type':'application/json'});
async function json(url,body,token=admin,key=admin,method='POST'){
  const r=await fetch(url,{method,headers:{...headers(token,key),Prefer:'return=representation'},...(body===undefined?{}:{body:JSON.stringify(body)})});
  const data=await r.json().catch(()=>null);
  return {status:r.status,data};
}
async function success(url,body,token=admin,key=admin,method='POST'){
  const r=await json(url,body,token,key,method);assert.ok(r.status>=200&&r.status<300,'HTTP '+r.status+' at '+new URL(url).pathname);return r.data;
}
const rest=(table,body)=>success(base+'/rest/v1/'+table,body);
const pass=label=>console.log('PASS '+label);
async function fixture(suffix,mode='solo'){
  const email='ns-replay-'+suffix+'-'+randomUUID()+'@example.test', password='Qa7!'+randomBytes(18).toString('hex');
  const user=await success(base+'/auth/v1/admin/users',{email,password,email_confirm:true,app_metadata:{app_code:'naxa-services'}});
  assert.match(user.id,/^[0-9a-f-]{36}$/);
  const [org]=await rest('ns_organizations',{display_name:'Replay '+suffix,business_mode:mode});
  const login='NS-'+randomBytes(5).toString('hex').toUpperCase();
  const [account]=await rest('ns_accounts',{auth_user_id:user.id,login_id:login,auth_alias:email,password_change_required:false});
  const [member]=await rest('ns_members',{org_id:org.id,account_id:account.id,display_name:'Recette '+suffix,role_code:'promoter'});
  const [site]=await rest('ns_sites',{org_id:org.id,code:'REPLAY',name:'Recette isolée'});
  await rest('ns_member_scopes',{org_id:org.id,member_id:member.id,scope_type:'organization',scope_id:org.id,can_read:true,can_operate:true,can_manage:true});
  return {user,org,member,site,login,password,device:{installation_id:randomUUID(),platform:'web',label:'Replay'}};
}
const act=(action,body={},token=anon)=>json(gateway,{app_code:'naxa-services',action,...body},token,anon);
async function login(f){const r=await act('login',{identifier:f.login,password:f.password,device:f.device});assert.equal(r.status,200,'positive login');assert.equal(r.data.account.organization_id,f.org.id);assert.deepEqual(r.data.account.active_site_ids,[f.site.id]);assert.ok(r.data.access_token&&r.data.refresh_token&&r.data.device_id);return r.data;}

try {
  await start('auth');
  const scoped=await fixture('SUBORDINATE','multi_site_network');
  const [otherSite]=await rest('ns_sites',{org_id:scoped.org.id,code:'OTHER',name:'Other site'});
  const [post]=await rest('ns_workstations',{org_id:scoped.org.id,site_id:scoped.site.id,code:'LOCALPOST',name:'Assigned post',kind:'cashier'});
  const [sibling]=await rest('ns_workstations',{org_id:scoped.org.id,site_id:scoped.site.id,code:'SIBPOST',name:'Unassigned sibling',kind:'cashier'});
  const [foreignPost]=await rest('ns_workstations',{org_id:scoped.org.id,site_id:otherSite.id,code:'FOREIGNPOST',name:'Other site post',kind:'cashier'});
  // The same restricted site grant must constrain even a manager or promoter.
  const scopedRoles=['site_manager','workstation_manager','cashier','receptionist','hair_stylist','pressing_operator','stock_manager','accountant','network_manager','promoter'];
  let lastAuthorizedName;
  for(const role of scopedRoles){
    const manager=['site_manager','network_manager','promoter'].includes(role);
    const entry={role,scope:manager?'site':'workstation'};
    const email='ns-scope-'+randomUUID()+'@example.test',password='Qa7!'+randomBytes(18).toString('hex');
    const user=await success(base+'/auth/v1/admin/users',{email,password,email_confirm:true,app_metadata:{app_code:'naxa-services'}});
    const loginId='NS-'+randomBytes(5).toString('hex').toUpperCase();
    const [account]=await rest('ns_accounts',{auth_user_id:user.id,login_id:loginId,auth_alias:email,password_change_required:false});
    const [member]=await rest('ns_members',{org_id:scoped.org.id,account_id:account.id,display_name:'Scoped '+entry.role,role_code:entry.role});
    const narrow=entry.scope==='workstation';
    await rest('ns_member_scopes',{org_id:scoped.org.id,member_id:member.id,scope_type:entry.scope,scope_id:narrow?post.id:scoped.site.id,site_id:scoped.site.id,workstation_id:narrow?post.id:null,can_read:true,can_operate:true,can_manage:manager||role==='workstation_manager'});
    const device={installation_id:randomUUID(),platform:'web',label:'Scope replay'};
    const signed=await act('login',{identifier:loginId,password,device});
    assert.equal(signed.status,200);
    assert.deepEqual(signed.data.account.active_site_ids,narrow?[]:[scoped.site.id]);
    const rights=await act('subscription_access',{},signed.data.access_token);
    assert.equal(rights.status,200);assert.equal(rights.data.offline_scope,null);
    const cross=await json(base+'/rest/v1/ns_sites?select=id&id=eq.'+otherSite.id,undefined,signed.data.access_token,anon,'GET');

    assert.ok(cross.status===200&&Array.isArray(cross.data)&&cross.data.length===0||cross.status===403,'foreign site denied');
    const assigned=await json(base+'/rest/v1/ns_workstations?select=id&id=in.('+[post.id,sibling.id,foreignPost.id].join(',')+')',
      undefined,signed.data.access_token,anon,'GET');
    assert.equal(assigned.status,200,'positive workstation read');
    assert.deepEqual(assigned.data.map(row=>row.id).sort(),(narrow?[post.id]:[post.id,sibling.id]).sort(),
      'real workstation read set must omit foreign site and respect assigned post');
    if(['site_manager','workstation_manager','cashier'].includes(role)){
    // Count totals must obey the same scope as returned rows; a hidden row may not inflate a counter.
    const counted=await fetch(base+'/rest/v1/ns_workstations?select=id&id=in.('+[post.id,sibling.id,foreignPost.id].join(',')+')&limit=1',{
      headers:{apikey:anon,Authorization:'Bearer '+signed.data.access_token,Prefer:'count=exact'},
    });
    assert.ok([200,206].includes(counted.status),'workstation count request HTTP '+counted.status);
    const countRange=counted.headers.get('content-range')||'';
    assert.equal(countRange.split('/').at(-1),String(narrow?1:2),'exact count must exclude inaccessible workstations');
    const page=await counted.json();
    assert.equal(page.length,1,'limited page cannot replace exact count');
    if(narrow)assert.equal(page[0].id,post.id,'narrow counter must describe the assigned workstation');
    }
    const name='NS-replay-'+entry.role;
    const patch=(id)=>json(base+'/rest/v1/ns_workstations?id=eq.'+id,{name},signed.data.access_token,anon,'PATCH');
    const own=await patch(post.id), foreign=await patch(foreignPost.id);
    assert.ok([200,204,403].includes(own.status),'unexpected own write status');
    assert.ok([200,204,403].includes(foreign.status),'unexpected foreign write status');
    const rows=await success(base+'/rest/v1/ns_workstations?select=id,name&id=in.('+[post.id,foreignPost.id].join(',')+')',
      undefined,admin,admin,'GET');
    const persisted=new Map(rows.map(row=>[row.id,row.name]));
    if(manager)lastAuthorizedName=name;
    assert.equal(persisted.get(post.id),lastAuthorizedName,'only a manager with the current site grant may rename the post');
    assert.equal(persisted.get(foreignPost.id),'Other site post','foreign-site write never persisted');
    await act('logout',{device},signed.data.access_token);
  }
  pass('real subordinate roles: no organization offline grant, no widening workstation scope, foreign site denied');
  pass('B1_TEN_REAL_JWT_ROLES_PASS read, write, offline and foreign site denials');
  pass('B1_WORKSTATION_ISOLATION_REAL_PASS assigned and sibling reads, authorized site writes, foreign site immutable');
  pass('B1_WORKSTATION_SCOPED_COUNT_REAL_PASS exact totals exclude inaccessible rows even with limited page');

  const owner = await fixture('SUSPENSION', 'multi_site_network');
  const otherOwner = await fixture('FOREIGN_OWNER', 'multi_site_network');
  const ownerSession = await login(owner);
  const otherSession = await login(otherOwner);
  const staffName = 'Disposable receptionist ' + randomBytes(5).toString('hex');
  const created = await act('provision_member', {
    display_name: staffName,
    role_code: 'receptionist',
    scopes: [{scope_type:'site', site_id:owner.site.id}]
  }, ownerSession.access_token);
  assert.equal(created.status, 200, 'authorized provisioning');
  assert.equal(created.data.password_change_required, true);
  const roster = await act('list_staff_b1', {}, ownerSession.access_token);
  assert.equal(roster.status, 200);
  const target = roster.data.members.filter(row => row.display_name === staffName);
  assert.equal(target.length, 1);
  const device = {installation_id:randomUUID(), platform:'web', label:'Disposable rights fixture'};
  const pre = await act('login', {identifier:created.data.login_id, password:created.data.temporary_password, device});
  assert.equal(pre.status, 200);
  assert.equal(pre.data.require_password_change, true);
  const password = 'Qa9!'+randomBytes(24).toString('hex');
  const rotated = await act('change_password', {
    current_password:created.data.temporary_password, new_password:password, refresh_token:pre.data.refresh_token
  }, pre.data.access_token);
  assert.equal(rotated.status, 200);
  assert.equal(rotated.data.require_password_change, false);
  assert.deepEqual(rotated.data.account.active_site_ids, [owner.site.id]);
  assert.equal((await act('list_own_devices', {}, rotated.data.access_token)).status, 200);
  assert.ok((await act('suspend_staff_b1', {member_id:target[0].id}, otherSession.access_token)).status >= 400);
  assert.ok((await act('suspend_staff_b1', {member_id:target[0].id}, rotated.data.access_token)).status >= 400);
  const suspended = await act('suspend_staff_b1', {member_id:target[0].id}, ownerSession.access_token);
  assert.equal(suspended.status, 200);
  assert.equal(suspended.data.suspended, true);
  assert.equal((await act('list_own_devices', {}, rotated.data.access_token)).status, 401);
  assert.ok((await act('refresh', {refresh_token:rotated.data.refresh_token, device})).status >= 400);
  assert.equal((await act('login', {identifier:created.data.login_id,password,device})).status, 401);
  assert.equal((await act('list_own_devices', {}, otherSession.access_token)).status, 200);
  const repeated = await act('suspend_staff_b1', {member_id:target[0].id}, ownerSession.access_token);
  assert.equal(repeated.status, 200);
  assert.equal(repeated.data.already_suspended, true);
  pass('B1_LOCAL_GOTRUE_SUSPENSION_PASS owner only; revoked session, refresh and new login denied; other tenant unchanged');
} finally {
  await stop();
}
