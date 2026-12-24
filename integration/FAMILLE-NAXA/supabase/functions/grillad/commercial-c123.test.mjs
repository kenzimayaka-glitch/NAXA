import test from 'node:test';import assert from 'node:assert/strict';import {handle} from './handler.mjs';
const env={url:'https://test.supabase.co',key:'public-test-key',service:'server-only-fixture',origins:['https://grillad.test']},id='12345678-1234-1234-1234-123456789abc';
const req=(body,token='')=>new Request('https://test.supabase.co/functions/v1/grillad',{method:'POST',headers:{Origin:'https://grillad.test',...(token?{Authorization:'Bearer '+token}:{})},body:JSON.stringify(body)});
const json=(x,status=200)=>new Response(JSON.stringify(x),{status});
const bonus={action:'team_bonus',revision:1,pool:7000,month:'2026-12-01',employees:[id]};
const roster={action:'roster',employee:id,revision:1,month:'2028-02-01',days:Array(29).fill({state:'rest'})};
const award={action:'payroll_award',employee:id,kind:'fixed',from:'2026-12-01',to:'2026-12-31'};
const sale={action:'sell_offer',event:id,payload:{offer:id,revision:2,received:500,method:'cash'}};
for(const [label,data] of [
 ['duplicate beneficiary',{...bonus,employees:[id,id.toUpperCase()]}],
 ['invalid month',{...bonus,month:'2026-13-01'}],
 ['noncanonical month',{...bonus,month:'2026-12-02'}],
 ['missing leap day',{...roster,days:roster.days.slice(1)}],
 ['extra day',{...roster,month:'2026-02-01'}],
 ['reverse period',{...award,from:'2027-01-01'}],
 ['impossible date',{...award,to:'2027-02-29'}],
 ['unapproved amount',{...award,event:id}],
 ['invalid offer revision',{...sale,payload:{...sale.payload,revision:0}}]
])test(label+' blocked before RPC',async()=>{
 let calls=0;
 const r=await handle(req({...data,org:id,site:id},'caller'),env,async()=>{calls++;return json({})});
 assert.equal(r.status,400);assert.equal(calls,0);
});
for(const data of [bonus,roster,award,sale])test(data.action+' forwards scoped caller',async()=>{
 const calls=[];
 const r=await handle(req({...data,org:id,site:id},'caller'),env,async(u,i)=>{calls.push([u,i.headers.Authorization,JSON.parse(i.body)]);return json({})});
 assert.equal(r.status,200);assert.equal(calls.length,1);
 const [url,auth,p]=calls[0];
 assert.ok(url.endsWith('/grillad_'+data.action));assert.equal(auth,'Bearer caller');
 assert.equal(p.p_org,id);assert.equal(p.p_site,id);
 if(data===sale){assert.equal(p.p_event,id);assert.deepEqual(p.p_payload,sale.payload)}
});
