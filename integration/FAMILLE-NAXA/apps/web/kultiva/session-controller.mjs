// Candidate integration only. Trusted host supplies an in-memory token provider and site binding.
import {compareDeliveries} from './delivery-comparison.mjs';
import {canonicalPreflight} from './canonical-core.mjs';
import {readSiteSession,readSiteRoles,changeSiteRole,readCanonical} from './canonical-transport.mjs';
import {planCanonicalReconciliation,executeCanonicalSync,openCanonicalCheckpointStore} from './canonical-sync.mjs';
const stable=v=>Array.isArray(v)?v.map(stable):v&&typeof v==='object'?Object.fromEntries(Object.keys(v).sort().map(k=>[k,stable(v[k])])):v;
const equal=(a,b)=>JSON.stringify(stable(a))===JSON.stringify(stable(b));
export function createSessionController({base,scope,getToken,fetcher=globalThis.fetch,openStore=openCanonicalCheckpointStore}){
 const binding=Object.freeze({siteId:scope?.siteId,organizationId:scope?.organizationId});
 if(typeof getToken!=='function')throw Error('NO_IDENTITY_PROVIDER');
 let closed=false,review=null;
 const active=()=>{if(closed)throw Error('SESSION_CLOSED')};
 async function session(){active();const token=await getToken();active();const identity=await readSiteSession(base,token,binding,fetcher);active();return {token,identity}}
 async function admin(){const x=await session();if(x.identity.role!=='administrator')throw Error('ADMIN_REQUIRED');return x}
 async function currentAdmin(initial){
  const current=await admin();
  if(current.identity.actorId!==initial.identity.actorId||current.identity.roleVersion!==initial.identity.roleVersion||
    current.token!==initial.token)throw Error('IDENTITY_CHANGED');
  active();
 }
 return {
  scope:binding,
  close(){closed=true;review=null},
  async session(){return (await session()).identity},
  async compareDeliveries(){
   review=null;
   const initial=await admin();
   const result=await compareDeliveries({base,scope:binding,token:initial.token,fetcher,active});
   await currentAdmin(initial);
   return result;
  },
  async directory(){const x=await admin();const result=await readSiteRoles(base,x.token,binding,fetcher);await currentAdmin(x);return result},
  async change(change){review=null;const x=await admin();const result=await changeSiteRole(base,x.token,binding,change,fetcher);await currentAdmin(x);return result},
  async preview(local){review=null;const x=await admin();const remote=await readCanonical(base,x.token,binding,fetcher);await currentAdmin(x);const preflight=canonicalPreflight(local,binding.siteId);const plan=planCanonicalReconciliation(remote,binding,preflight);if(!plan?.ready)return {ready:false,unsupported:preflight?.unsupported.length??0,conflict:plan?.conflict??null};review={actorId:x.identity.actorId,roleVersion:x.identity.roleVersion,revision:remote.revision,preflight:JSON.parse(JSON.stringify(preflight))};return {ready:true,revision:remote.revision,pending:plan.pending.length,observed:plan.observed.length}},
  async confirm(local){const expected=review;review=null;if(!expected)throw Error('REVIEW_REQUIRED');const x=await admin();if(x.identity.actorId!==expected.actorId||x.identity.roleVersion!==expected.roleVersion)throw Error('IDENTITY_CHANGED');const pf=canonicalPreflight(local,binding.siteId);if(!equal(pf,expected.preflight))throw Error('LOCAL_JOURNAL_CHANGED');const store=await openStore(binding,x.identity.actorId);
   try{
    // Revalidate before each network operation, not just once at the batch boundary.
    const checkedFetch=async(...args)=>{
     await currentAdmin(x);
     if(!equal(canonicalPreflight(local,binding.siteId),expected.preflight))throw Error('LOCAL_JOURNAL_CHANGED');
     return fetcher(...args);
    };
    const outcome=await executeCanonicalSync({base,token:x.token,scope:binding,actorId:x.identity.actorId,
     preflight:expected.preflight,knownRevision:expected.revision,confirm:true,store,fetcher:checkedFetch});
    await currentAdmin(x);return outcome;
   }finally{store.close?.()}
  }
 };
}
