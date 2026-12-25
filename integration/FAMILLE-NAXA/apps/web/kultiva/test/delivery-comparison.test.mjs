import assert from 'node:assert/strict';
import {canonicalApply,canonicalSeed} from '../canonical-core.mjs';
import {createSessionController} from '../session-controller.mjs';
const id=n=>'81000000-0000-4000-8000-'+String(n).padStart(12,'0');
const scope={siteId:id(1),organizationId:id(2)};
let state=canonicalSeed(scope.siteId,'Lab');
function step(n,entity,kind,payload,expectedVersion=0) {
  const next=canonicalApply(state,scope.siteId,{id:id(n),farmId:scope.siteId,entityId:id(entity),kind,payload,expectedVersion});
  assert(next.ok,next.reason);
  state=next.state;
}
step(3,3,'plot.create',{name:'P',areaM2:100});
step(4,4,'cycle.create',{plotId:id(3),crop:'Maïs',start:'2026-12-01'});
step(5,5,'event.record',{cycleId:id(4),date:'2026-12-02',type:'harvest',note:'R',quantity:10000,unit:'g'});
step(6,6,'offer.create',{lotId:id(5),title:'Maïs',quantityG:8000,priceXafPerKg:1000});
step(7,7,'order.reserve',{offerId:id(6),buyerAlias:'synthetic',quantityG:4000},1);
step(8,7,'order.partial',{quantityG:1000,reference:'Lot-A'},1);
step(9,7,'order.partial',{quantityG:1500,reference:'Lot-B'},2);
step(10,7,'order.partial',{quantityG:1500,reference:'Lot-C'},3);
const event=(n,reference,amountXaf)=>({
  receipt:{...scope,eventId:id(20+n),entryId:id(30+n),sequence:String(n),state:'acknowledged',
      version:1,posted:false,verifiedPayment:false},
  command:{expectedVersion:0,payload:{kind:'record',date:'2026-12-03',nature:'income',amountXaf,reference}}
});
let drift=false,changed=false,cut=false,other=false,role='administrator',reads=0;
const fetcher=async(url,init)=>{
  const body=JSON.parse(init.body);
  assert.equal(body.siteId,scope.siteId);
  if(url.endsWith('/v1/session'))return Response.json({...scope,actorId:id(42),roleVersion:changed&&reads?2:1,role,active:true});
  if(url.endsWith('/v1/canonical/read'))return Response.json({...scope,revision:state.outbox.length,snapshot:state});
  assert(url.endsWith('/v1/finance/pull'));
  ++reads;
  if(drift&&body.after==='2')return Response.json({...scope,next:'3',hasMore:false,events:[event(3,'Lot-C',1500)]});
  if(cut)throw Error('LINK_LOST');
  return Response.json({...scope,siteId:other?id(90):scope.siteId,next:'2',hasMore:false,
    events:body.after==='0'?[event(1,'lot-a',1000),event(2,'Lot-B',1499)]:[]});
};
const c=createSessionController({base:'http://127.0.0.1:12121',scope,getToken:async()=>'isolated',fetcher});
const before=JSON.stringify(state);
cut=true;
await assert.rejects(c.compareDeliveries(),/LINK_LOST/);
cut=false;
const outcome=await c.compareDeliveries();
assert.deepEqual(outcome,{siteId:scope.siteId,revision:8,cursor:'2',matched:1,review:1,missing:1,verifiedPayment:false,posted:false});
assert(!JSON.stringify(outcome).includes('synthetic'));
drift=true;await assert.rejects(c.compareDeliveries(),/JOURNAL_CHANGED/);drift=false;
other=true;await assert.rejects(c.compareDeliveries(),/INVALID_PAGE/);other=false;
role='field';await assert.rejects(c.compareDeliveries(),/ADMIN_REQUIRED/);role='administrator';
reads=0;changed=true;await assert.rejects(c.compareDeliveries(),/IDENTITY_CHANGED/);
c.close();await assert.rejects(c.compareDeliveries(),/SESSION_CLOSED/);
assert.equal(JSON.stringify(state),before);
console.log('AGRICOLTE_READBACK_PASS 8 events, 3 deliveries, matches=1 discrepancies=1 missing=1, reconnect, role and site denied');

for(const mode of ['revoke','roleVersion','actor','token','offline','crossSite','close']){
 let identity={...scope,actorId:id(42),roleVersion:1,role:'administrator',active:true};
 let token='fixture',interrupted=true;
 const members=[{actorId:id(43),role:'field',active:true,version:1}];
 const session=createSessionController({base:'http://127.0.0.1:12121',scope,getToken:()=>token,fetcher:async url=>{
  if(url.endsWith('/v1/session'))return Response.json(identity);
  assert(url.endsWith('/v1/roles'));
  if(interrupted)switch(mode){
   case 'revoke':identity.role='viewer';break;
   case 'roleVersion':identity.roleVersion++;break;
   case 'actor':identity.actorId=id(44);break;
   case 'token':token='replacement';break;
   case 'offline':throw Error('DISCONNECT');
   case 'crossSite':return Response.json({...scope,siteId:id(93),members});
   case 'close':session.close();break;
  }
  return Response.json({...scope,members});
 }});
 await assert.rejects(session.directory(),/ADMIN_REQUIRED|IDENTITY_CHANGED|SESSION_CLOSED|INVALID_DIRECTORY|DISCONNECT/);
 interrupted=false;
 if(mode==='close'||mode==='revoke')await assert.rejects(session.directory(),/SESSION_CLOSED|ADMIN_REQUIRED/);
 else assert.deepEqual((await session.directory()).members,members);
 session.close();
}
console.log('AGRICOLTE_DIRECTORY_PASS · reassignment, changed administrator, transport interruption and cross-site denial');
