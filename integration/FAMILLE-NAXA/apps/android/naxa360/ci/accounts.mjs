// Integration harness. No production providers or credentials, no linked project.
import {randomUUID} from "node:crypto";
import assert from "node:assert/strict";
const {GITHUB_REPOSITORY,GITHUB_ACTIONS,API_URL,ANON_KEY,SERVICE_ROLE_KEY}=process.env;
assert(GITHUB_ACTIONS==='true' && GITHUB_REPOSITORY==='kenzimayaka-glitch/NAXA');
assert(API_URL==='http://127.0.0.1:54321' && ANON_KEY && SERVICE_ROLE_KEY);
async function auth(path,key,token,data) {
  return fetch(API_URL+'/auth/v1/'+path, {
    method:data?'POST':'GET',redirect:'error',signal:AbortSignal.timeout(6000),
    headers:{authorization:'Bearer '+token,apikey:key,'content-type':'application/json'},
    body:data?JSON.stringify(data):undefined
  });
}
const uuid=n=>'80000000-0000-4000-8000-'+String(n).padStart(12,'0');
const roles=new Map();
const grants=new Map();
for (const n of [1,2]) {
  const credentials={email:randomUUID()+'@example.test',password:randomUUID()+'Aa4!'};
  const seed=await auth('admin/users',SERVICE_ROLE_KEY,SERVICE_ROLE_KEY,{...credentials,email_confirm:true});
  assert(seed.ok,'Cannot provision local Auth user');
  const {id}=await seed.json();
  const login=await auth('token?grant_type=password',ANON_KEY,ANON_KEY,credentials);
  assert(login.ok,'Cannot open temporary Auth session');
  const {user,access_token}=await login.json();
  assert(user.id===id && id && access_token);
  const role={n,id,active:true,site:n===1?'north':'south',org:n===1?'farm':'coop',agent:n===1?'agent':'second',
    session:randomUUID(),field:{siteId:uuid(10*n+1),organizationId:uuid(10*n+2),actorId:uuid(10*n+3)}};
  roles.set(id,role);
  grants.set(n,access_token);
}
assert(roles.size===2);
async function principal(token) {
  if(!token) return null;
  const response=await auth('user',ANON_KEY,token);
  if(!response.ok)return null;
  const role=roles.get((await response.json()).id);
  return role && !role.closed && grants.get(role.n)===token ? role:null;
}
const reply=(body={},status=200)=>Response.json(body,{status,headers:{'cache-control':'no-store'}});
import {createCalculationHandler} from '../../../naxa360/api/service.mjs';
const live=createCalculationHandler({
  clock:()=>new Date('2026-12-25T00:00:00.000Z'),
  authenticate:async t=>{
    const p=await principal(t);
    return p?{subject:p.id,tenantId:p.org}:null;
  },
  repository:{
    membership:subject=>{
      const p=roles.get(subject);
      return {actorId:p.id,tenantId:p.org,active:p.active,grants:[
        {subjectId:p.agent,scope:{unitId:p.site},types:['target'],capabilities:['preview']}]};
    },
    policies:q=>[{tenantId:q.tenantId,policyId:'target',version:1,type:'target',scope:{},priority:0,
      validFrom:'2026-01-01T00:00:00.000Z',validTo:null,status:'published',payload:{target:100,direction:'higher'}}],
    facts:q=>{
      const p=[...roles.values()].find(r=>r.agent===q.subjectId);
      if(p.revokeOnRead)p.active=false;
      return {...q,input:{actual:p.n===1?80:54},factIds:['fact-'+p.n]};
    },
    recordOnce:()=>{throw Error('Preview only')}
  }
});
export async function lab(req,legacy) {
  const path=new URL(req.url).pathname;
  const token=req.headers.get('authorization')?.slice(7);
  if(path.startsWith('/__ci/')) {
    if(req.method!=='POST')return reply({},405);
    const login=/^\/__ci\/open\/([12])$/.exec(path);
    if(login)return reply({access:grants.get(Number(login[1]))});
    const role=await principal(token);
    if(!role)return reply({},401);
    if(path==='/__ci/downgrade')role.revokeOnRead=true;
    else if(path==='/__ci/logout'){
      const result=await auth('logout?scope=local',ANON_KEY,token,{});
      if(!result.ok)return reply({},503);
      role.closed=true; // Local audience also blocks outstanding JWTs until expiry.
      grants.delete(role.n);
    } else return reply({},404);
    return reply();
  }
  return token?.includes('.') ? live(req):legacy(req);
}
