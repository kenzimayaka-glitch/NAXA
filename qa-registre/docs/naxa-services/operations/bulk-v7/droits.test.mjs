// Node 24. Évaluation des corps du candidat avec transport en mémoire uniquement.
import {test} from 'node:test';
import assert from 'node:assert/strict';
import {readFileSync} from 'node:fs';
import {stripTypeScriptTypes} from 'node:module';
import * as policy from '../../../../supabase/functions/naxa-services-auth/scope_contract.ts';
const code=readFileSync(new URL('../../../../supabase/functions/naxa-services-auth/index.ts',import.meta.url),'utf8');
function part(first,last) {
  const start=code.indexOf(first),end=code.indexOf(last,start+1);
  assert.ok(start>=0 && end>start);
  return stripTypeScriptTypes(code.slice(start,end));
}
const handlers=[
  part('function actorCanManageSite(','async function createSite('),
  part('async function createWorkstation(','async function adminCreateAuthUser('),
  part('async function provisionMember(','async function listRecoveryRequests('),
  part('async function acceptLegalDocument(','async function setMemberPreferredLocale(')
].join('\n');
const roles=['promoter','network_manager','site_manager','workstation_manager','cashier','receptionist','hair_stylist','pressing_operator','stock_manager','accountant'];
const grant={scope_type:'site',site_id:'A',can_read:true,can_operate:true,can_manage:true};
const account=(role='promoter')=>({authUserId:'operator',member:{id:'m',role_code:role,org_id:'org'},scopes:[grant]});
const place={scope_type:'workstation',workstation_id:'W',site_id:'A'};
const activate={role_code:'cashier',display_name:'Essai',scopes:[place]};
function fixture(role){
  const state={actor:account(role),active:true,station:true,created:0,scopes:[],legal:new Map(),journal:[],faults:[]};
  const api={...policy,Deno:{env:{get:()=> 'example.invalid'}},actorContext:async()=>state.actor,
    accountByLoginId:async()=>null,temporaryPassword:()=>'synthetic-only',secureRandom:()=>'non-routable',
    serviceHeaders:h=>h,adminCreateAuthUser:async()=>{state.created++;return 'u';},
    adminDeleteAuthUser:async()=>{state.created--;},
    auditAction:async(...args)=>{state.journal.push(args);},
    rest:async(path,req={})=>{
      const url=new URL(path,'https://fixture.invalid/'),query=url.searchParams;
      if(req.method==='POST'){
        const b=JSON.parse(req.body);
        if(path==='ns_accounts')return [{id:'account'}];
        if(path==='ns_members')return [{id:'staff'}];
        if(path==='ns_member_scopes'){state.scopes.push(...b);return [];}
        if(path.startsWith('ns_legal_acceptances?')){
          assert.equal(query.get('on_conflict'),'member_id,document_type,document_version');
          assert.match(req.headers.Prefer,/ignore-duplicates/);
          const key=[b.member_id,b.document_type,b.document_version].join('/');
          if(!state.legal.has(key))state.legal.set(key,{id:'consent-'+state.legal.size,...b});
          return [];
        }
      }
      assert.equal(query.get('org_id'),'eq.org');
      if(url.pathname==='/ns_legal_acceptances'){
        const key=['member_id','document_type','document_version'].map(f=>query.get(f).slice(3)).join('/');
        return [state.legal.get(key)].filter(Boolean);
      }
      if(url.pathname==='/ns_sites'){
        return query.get('id')==='eq.A' && (state.active||!query.has('status'))?[{id:'A'}]:[];
      }
      if(url.pathname==='/ns_workstations'){
        assert.equal(query.get('site_id'),'eq.A');
        const rows=['W','V'].map(id=>({id,site_id:'A',status:id==='W'&&!state.station?'inactive':'active',name:id,kind:'cashier',code:id,capacity:1}));
        return rows.filter(row=>(!query.has('id')||query.get('id')==='eq.'+row.id)&&
           (!query.has('status')||query.get('status')==='eq.'+row.status)&&(!query.has('code')||query.get('code')==='eq.'+row.code));
      }
      throw Error('unexpected route');
    }};
  return Object.assign(state,new Function(...Object.keys(api),handlers+'\nreturn {provisionMember,listWorkstations,createWorkstation,acceptLegalDocument}')( ...Object.values(api)));
}
test('S01-01 · les dix profils ne relisent pas les emplacements du site suspendu',async()=>{
 for (const role of roles){
  const x=fixture(role);
  assert.equal((await x.listWorkstations({site_id:'A'})).body.workstations.length,2);
  x.active=false;
  assert.equal((await x.listWorkstations({site_id:'A'})).status,404);
  x.active=true;x.actor.scopes=[{...grant,...place}];
  assert.deepEqual((await x.listWorkstations({site_id:'A'})).body.workstations.map(w=>w.id),['W']);
  assert.equal((await x.listWorkstations({site_id:'B'})).status,403);
 }
});
test('S01-02 · aucune attribution sur un site suspendu',async()=>{
 const x=fixture();x.active=false;
 assert.equal((await x.provisionMember({...activate,scopes:[grant]})).status,400);assert.equal(x.created,0);
});
test('S01-03 · aucune attribution sur un emplacement inactif',async()=>{
 const x=fixture();x.station=false;
 assert.equal((await x.provisionMember(activate)).status,400);assert.equal(x.created,0);
});
test('S01-04 · 100 couples créateur et rôle, 24 admissions et 76 refus',async()=>{
 let ok=0;
 for (const [i,role] of roles.entries())for (const [j,target] of roles.entries()){
  const x=fixture(role),allowed=i<3&&j>i;
  const result=await x.provisionMember({...activate,role_code:target});
  assert.equal(result.status,allowed?200:403,role+'/'+target);
  assert.equal(x.created,+allowed);assert.equal(x.journal.length,+allowed);
  if(allowed){
    ok++;assert.equal(result.body.password_change_required,true);
    assert.deepEqual(x.scopes,[{org_id:'org',member_id:'staff',scope_type:'workstation',site_id:'A',workstation_id:'W',scope_id:'W',can_read:true,can_operate:true,can_manage:target==='workstation_manager'}]);
  }
  x.actor.scopes=[{...grant,...place}];
  assert.equal((await x.provisionMember({...activate,role_code:target})).status,403);
  assert.equal(x.created,+allowed);
 }
 assert.equal(ok,24);
});
test('S01-05 · lecture active ou hors ligne, retrait de délégation et création de poste',async()=>{
 for(const role of roles){
  const x=fixture(role),org={...grant,scope_type:'organization',org_id:'org',member_id:'m'};
  assert.equal(policy.allowsOrganizationOffline(role,[org]),['promoter','network_manager'].includes(role));
  assert.equal(policy.allowsOrganizationOffline(role,[{...org,can_manage:false}]),false);
  const sites=[{org_id:'org',status:'active',id:'A'},{org_id:'org',status:'suspended',id:'B'},{org_id:'other',id:'C',status:'active'}];
  assert.deepEqual(policy.authorizedActiveSites('m','org',[org],sites),['A']);
  assert.deepEqual(policy.authorizedActiveSites('m','org',[{...org,member_id:'other'}],sites),[]);
  x.active=false;
  assert.equal((await x.createWorkstation({site_id:'A',name:'Atelier',code:'XX',capacity:1,kind:'cashier'})).status,roles.indexOf(role)<3?404:403);
 }
});
test('S01-06 · deux sessions concurrentes restent attachées au bon consentement après changement de profil',async()=>{
 const x=fixture(),body={document_version:'2026-11-v1',document_type:'terms',locale:'fr',member_id:'autre'};
 for(const document_type of ['terms','privacy']){
  const data={...body,document_type};
  assert.equal((await x.acceptLegalDocument({...data,locale:'ff-CM'})).status,400);
  assert.equal((await x.acceptLegalDocument({...data,document_version:'2025-11-v1'})).status,400);
  const responses=await Promise.all(['fr','en'].map(locale=>x.acceptLegalDocument({...data,locale})));
  assert.deepEqual(responses.map(r=>r.body.saved),[true,true]);
 }
 assert.equal(x.legal.size,2);
 assert.equal(x.journal[0][5],x.journal[1][5]);
 x.actor.member.id='autre';assert.equal((await x.acceptLegalDocument(body)).status,200);
 assert.equal(x.legal.size,3);
 x.actor=null;assert.equal((await x.acceptLegalDocument(body)).status,401);
 assert.equal(x.legal.size,3);
});
