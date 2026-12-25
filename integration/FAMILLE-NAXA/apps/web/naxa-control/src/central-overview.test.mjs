import test from 'node:test';
import assert from 'node:assert/strict';
import {createControlClient} from './client.mjs';
function scope(code,options={}){
 let allowed=true, reads=0;
 const calls=[];
 const api=createControlClient({url:"https://idupfjbkwjcavyisxteo.supabase.co",key:'sb_publishable_fixture',fetcher:async(url,init)=>{
  assert.equal(init.headers.authorization,'Bearer fixture');
  assert.equal(init.cache,'no-store');
  const path=new URL(url).pathname.split('/').at(-1);
  const body=JSON.parse(init.body);
  calls.push(path==='central'?body.action:path);
  if(path==='naxa_control_session_allowed')return Response.json(allowed);
  if(path==='naxa_control_dashboard')return Response.json({role:options.role||'administrator',applications:[{code,status:options.status||'active',id:options.swap&&reads?'changed':'fixture'}]});
  if(path==='central'&&body.action==='capabilities')return Response.json({admin:options.cap!==false && !(reads && options.revokeProduct)});
  reads++;
  if(options.drop)throw Error('connection closed');
  if(options.revoke)allowed=false;
  if(path==='grillad_central_overview')return Response.json({app:'grillad',organizations:1,active_subscriptions:0,open_support:2,private:'ignored'});
  assert.equal(body.action,'overview');
  return Response.json({rooms:1,active_accounts:3,open_tickets:options.invalid?-1:0,private:'ignored'});
 }});
 return {read:()=>api.centralOverview('fixture',code),calls};
}
for(const code of ['grillad','widemeet']){
 test(code+' read rechecks session and active assignment before displaying counts',async()=>{
  const s=scope(code);const r=await s.read();
  assert.equal(Object.keys(r).length,3);assert.equal(r.private,undefined);
  assert.equal(s.calls.at(-1),'naxa_control_dashboard');
 });
 test(code+' rejects ambassadors, planned teams and finance before the product call',async()=>{
  for(const opts of [{role:'brand_ambassador'},{role:'finance'},{status:'planned'}]){
   const s=scope(code,opts);await assert.rejects(s.read());assert.equal(s.calls.length,2);
  }
 });
 test(code+' interruptions, reassignment and revocation do not return stale values',async()=>{
  for(const opts of [{swap:true},{revoke:true},{drop:true}])await assert.rejects(scope(code,opts).read());
 });
}
test('WideMeet capability and numbers are mandatory',async()=>{
 const s=scope('widemeet',{cap:false});await assert.rejects(s.read());assert.ok(!s.calls.includes('overview'));
 await assert.rejects(scope('widemeet',{invalid:true}).read());
});

test('WideMeet refuses results when the product privilege is withdrawn during the read',async()=>{
 const s=scope('widemeet',{revokeProduct:true});
 await assert.rejects(s.read(),/ACCESS_DENIED/);
 assert.deepEqual(s.calls.slice(-3),['capabilities','overview','capabilities']);
});
