import assert from 'node:assert/strict';
import {randomUUID,randomBytes} from 'node:crypto';
import {spawn,execFileSync} from 'node:child_process';
import https from 'node:https';
import http from 'node:http';
import {readFile,stat,mkdtemp,rm} from 'node:fs/promises';
import {resolve,extname,sep} from 'node:path';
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


for(const version of ["auth-v54","auth"]){
 try{
  await start(version);
  const next=version==='auth';
  const f=await fixture('COMPAT','multi_site_network');
  const s=await login(f);
  const op=(action,body)=>act(action,body,s.access_token);
  const site=f.site.id,org=f.org.id;
  const change=async(table,id,status)=>{
   const rows=await success(base+'/rest/v1/'+table+'?id=eq.'+id,{status},admin,admin,'PATCH');
   assert.equal(rows[0].status,status);
  };
  const create=code=>op('create_workstation',{site_id:site,code,name:'Poste de recette',kind:'cashier',capacity:1});
  const list=()=>op('list_workstations',{site_id:site});
  const scope={scope_type:'site',site_id:site};
  const counts=()=>execFileSync('psql',[process.env.DB_URL,'-XAtq','-v','ON_ERROR_STOP=1','-c',"select (select count(*) from auth.users),(select count(*) from public.ns_accounts),(select count(*) from public.ns_members),(select count(*) from public.ns_member_scopes),(select count(*) from public.ns_workstations)"]).toString().trim();
  const guard=async(label,code,fn)=>{
    const before=counts();const result=await fn();const same=counts()===before;
    console.log('OBS',version,label,result.status,same?'unchanged':'changed');
    if(code!==null){assert.equal(result.status,code,label);assert.ok(same,label+' unexpected rows');}
    return result;
  };
  const add=scopes=>op('provision_member',{display_name:'Test local',role_code:'cashier',scopes});
  const post=await create('POSTE1');assert.equal(post.status,201);
  const id=post.data.workstation.id;
  assert.ok(id);const scoped={...scope,scope_type:'workstation',workstation_id:id};
  const active=await list();assert.equal(active.status,200);assert.deepEqual(active.data.workstations.map(x=>x.id),[id]);
  const ok=await add([scoped]);assert.equal(ok.status,200);assert.equal(ok.data.password_change_required,true);
  await guard('bad-reference',400,()=>add([{...scoped,workstation_id:randomUUID()}]));
  await change('ns_workstations',id,'inactive');
  assert.deepEqual((await list()).data.workstations,[]);
  await guard('inactive-assignment',next?400:null,()=>add([scoped]));
  await guard('multi-assignment',next?400:null,()=>add([scope,scoped]));
  await change('ns_workstations',id,'active');
  await change('ns_sites',site,'suspended');
  await guard('suspended-create',404,()=>create('POSTE2'));
  const locked=await guard('suspended-list',next?404:200,list);
  if(next)assert.ok(!locked.data.workstations);
  else assert.equal(locked.data.workstations.length,1);
  await guard('suspended-assignment',next?400:null,()=>add([scope]));
  await change('ns_sites',site,'active');
  const restored=await list();assert.equal(restored.status,200);assert.deepEqual(restored.data.workstations,active.data.workstations);
  assert.equal((await op('logout',{device:f.device})).status,200);
  await guard('after-logout',401,list);
  console.log('PASS CONTROL',version,'active site/post and reactivation preserve contract');
 }finally{await stop()}
}
console.log("PASS B5-01 isolated Auth compatibility and non-persistence on all candidate denials");
