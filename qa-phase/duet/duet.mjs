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

import {writeFile} from 'node:fs/promises';
const tmp=process.env.RUNNER_TEMP;
const authPath='/functions/v1/naxa-services-auth';
await start('auth');
const host=await fixture('HIERARCHY','multi_site_network');
const email='ns-replay-guest-'+randomUUID()+'@example.test',password='Qa7!'+randomBytes(18).toString('hex');
const user=await success(base+'/auth/v1/admin/users',{email,password,email_confirm:true,app_metadata:{app_code:'naxa-services'}});
const loginId='NS-'+randomBytes(5).toString('hex').toUpperCase();
const [account]=await rest('ns_accounts',{auth_user_id:user.id,login_id:loginId,auth_alias:email,password_change_required:false});
const [member]=await rest('ns_members',{org_id:host.org.id,account_id:account.id,display_name:'Recette Collaborateur',role_code:'cashier'});
await rest('ns_member_scopes',{org_id:host.org.id,member_id:member.id,scope_type:'site',scope_id:host.site.id,site_id:host.site.id,can_read:true,can_operate:true,can_manage:false});

const meeting=randomUUID();
for(const h of [true,false])await writeFile(tmp+'/ns-'+(h?'first':'second')+'.json',JSON.stringify({host:h,meeting,site:host.site.id,guest:member.id,login:h?host.login:loginId,password:h?host.password:password}),{mode:0o600});
let dropped=false;
const server=https.createServer({key:await readFile(tmp+'/ns-replay.key'),cert:await readFile(tmp+'/ns-replay.crt')},async(req,res)=>{
  try{
    const edge=req.url===authPath&&req.method==='POST';
    const rpc=req.method==='POST'&&['schedule_internal_meeting_details','respond_meeting_invitation','transition_internal_meeting','meeting_action'].some(n=>req.url==='/rest/v1/rpc/ns_'+n);
    if(!edge&&!rpc&&!(req.url.startsWith('/rest/v1/')&&req.method==='GET')){res.writeHead(403);res.end();return}
    const bytes=[];for await(const c of req)bytes.push(c);
    const data=Buffer.concat(bytes);
    if(edge){
      const b=JSON.parse(data);
      if(!/^[a-z_]+$/.test(b.action)||/(clock|attendance|sync_push)/.test(b.action)){res.writeHead(403);res.end();return}
      console.log('native request',b.action);
    }
    const dest=edge?gateway:base+req.url;
    const hdr={apikey:anon,Authorization:req.headers.authorization||'Bearer '+anon,'Content-Type':'application/json',Prefer:'return=representation',Connection:'close'};
    const r=await fetch(dest,{method:req.method,headers:hdr,body:(edge||rpc)?data:undefined,redirect:'error'});
    console.log('native response',edge?'auth':'rest',r.status);
    const bytesOut=Buffer.from(await r.arrayBuffer());
    if(!dropped&&req.url==='/rest/v1/rpc/ns_meeting_action'&&r.ok){
      dropped=true;console.log('native response lost after commit');res.writeHead(503);res.end();return;
    }
    if(!r.ok&&rpc)console.log('native response rpc failed',req.url,String(JSON.parse(bytesOut.toString()).code));
    res.writeHead(r.status,{Connection:'close','content-type':'application/json','content-length':bytesOut.length});res.end(bytesOut);
  }catch{res.writeHead(502);res.end()}
});
server.listen(8443,'127.0.0.1',()=>{console.log('READY_LOCAL_TLS')});
process.on('SIGTERM',async()=>{await stop();server.close();process.exit(0)});
