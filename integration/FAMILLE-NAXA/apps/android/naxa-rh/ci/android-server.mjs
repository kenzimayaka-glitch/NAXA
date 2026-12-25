// Local-only Android interop. No cloud identity or business data.
import {lab} from './accounts.mjs';
import {createServer} from 'node:http';
import assert from 'node:assert/strict';
import {directoryHandler} from '../server/directory.mjs';
const token='android-isolated-fixture';
let enabled=true, wrongSite=false, revokedInFlight=false;
const handle=directoryHandler({
  authenticate:t=>t===token? {active:true,subject:'user',organization:'farm',session:'session'}:null,
  membership:({subject,site,organization})=>({subject,site,organization,member:'reader',
     active:enabled,readDirectory:site==='north'}),
  list:({site,organization})=>{
     if(revokedInFlight)enabled=false;
     return [{organization,site:wrongSite?'away':site,id:'row',displayName:'Agent QA',privateNote:'not-for-client'}]
  }
});
if(process.env.FOCUS!=='true'){
const call=(data,org='farm')=>handle(new Request('http://127.0.0.1/v1/organizations/'+org+'/directory',{
 method:'POST',headers:{authorization:'Bearer '+token,'content-type':'application/json'},body:JSON.stringify(data)}));
const good={site:'north'};
assert.equal((await call(good,'other')).status,403);
assert.equal((await call({site:'other'})).status,403);
assert.equal((await call({...good,member:'admin'})).status,400);
wrongSite=true;
assert.equal((await call(good)).status,503);
wrongSite=false; revokedInFlight=true;
assert.equal((await call(good)).status,403);
enabled=true;revokedInFlight=false;
assert.deepEqual((await (await call(good)).json()).entries,[{id:'row',displayName:'Agent QA'}]);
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
