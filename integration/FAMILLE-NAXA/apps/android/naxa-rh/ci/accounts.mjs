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
import {directoryHandler} from '../server/directory.mjs';
const live=directoryHandler({
  authenticate:async t=>{
    const p=await principal(t);
    return p?{active:true,subject:p.id,organization:p.org,session:p.session}:null;
  },
  membership:({subject})=>{
    const p=roles.get(subject);
    return {organization:p.org,site:p.site,subject,active:true,member:p.agent,readDirectory:p.active};
  },
  list:({organization,site,member})=>{
    const p=[...roles.values()].find(r=>r.agent===member);
    if(p.revokeOnRead)p.active=false;
    return [{organization,site,id:'row-'+p.n,displayName:'Agent '+p.n,privateNote:'NEVER-DISPLAY'}];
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
    if(path==='/__ci/offline')role.cut=true;
    else if(path==='/__ci/downgrade')role.revokeOnRead=true;
    else if(path==='/__ci/logout'){
      const result=await auth('logout?scope=local',ANON_KEY,token,{});
      if(!result.ok)return reply({},503);
      role.closed=true; // Local audience also blocks outstanding JWTs until expiry.
      grants.delete(role.n);
    } else return reply({},404);
    return reply();
  }
  if(!token?.includes('.'))return legacy(req);
  const profile=await principal(token);
  if(profile?.cut){profile.cut=false;return reply({},503);}
  return live(req);
}
