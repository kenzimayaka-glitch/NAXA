// Local-only Android interop. No cloud identity or business data.
import {lab} from './accounts.mjs';
import {createServer} from 'node:http';
import assert from 'node:assert/strict';
import {createCalculationHandler} from '../../../naxa360/api/service.mjs';
const token='android-isolated-fixture';
const handle = createCalculationHandler({
  clock:()=>new Date("2026-12-25T00:00:00.000Z"),
  authenticate:t=>t===token? {subject:'agent',tenantId:'farm'}:null,
  repository:{
    membership:(subject,tenant)=>({active:true,actorId:subject,tenantId:tenant,grants:[
      {subjectId:'agent',scope:{unitId:'north'},types:['target'],capabilities:['preview']}
    ]}),
    policies:()=>[{tenantId:'farm',policyId:'target',version:1,type:'target',scope:{},priority:0,
      validFrom:'2026-01-01T00:00:00.000Z',validTo:null,status:'published',payload:{target:100,direction:'higher'}}],
    facts:q=>({...q,input:{actual:80},factIds:['isolated-1']}),
    recordOnce:()=>{throw Error('Read only')}
  }
});
if(process.env.FOCUS!=='true'){
const check=await handle(new Request('http://127.0.0.1/v1/tenants/farm/calculations/preview',{
 method:'POST',headers:{authorization:'Bearer '+token,'content-type':'application/json'},
 body:JSON.stringify({subjectId:'agent',scope:{unitId:'north'},type:'target',asOf:'2026-12-24T00:00:00.000Z'})
}));
assert.equal((await check.json()).calculation.achievementBps,'8000');
}
const server = createServer(async(req,res)=>{
  try {
    const payload=[];
    for await(const chunk of req) payload.push(chunk);
    const response=await lab(new Request('http://127.0.0.1'+req.url,{
      method:req.method, headers:req.headers, body:Buffer.concat(payload)
    }),handle);
    res.writeHead(response.status,Object.fromEntries(response.headers));
    res.end(await response.text());
  }catch {res.writeHead(500);res.end();}
});
server.listen(17863,'127.0.0.1',()=>console.log("Android lab ready"));
