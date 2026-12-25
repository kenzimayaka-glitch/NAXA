// Local-only Android interop. No cloud identity or business data.
import {lab} from './accounts.mjs';
import {createServer} from 'node:http';
import assert from 'node:assert/strict';

const token='android-isolated-fixture';
const id=n=>'80000000-0000-4000-8000-'+String(n).padStart(12,'0');
let revoked=false;
const handle=async request=>{
  const path=new URL(request.url).pathname;
  const user=request.headers.get('authorization')?.slice(7);
  if(![token,'denied-role','mixed-sites','revoked-after-read'].includes(user))return Response.json({},{status:401});
  const {siteId}=await request.json();
  if(siteId!==id(1))return Response.json({},{status:403});
  const scope={siteId,organizationId:id(2)};
  if(path==='/v1/session')return Response.json({...scope,active:user!=='revoked-after-read'||!revoked,
    role:user==='denied-role'?'finance':'field',actorId:id(3),roleVersion:1});
  if(path!=='/v1/canonical/field')return Response.json({},{status:404});
  if(user==='revoked-after-read')revoked=true;
  return Response.json({...scope,revision:1,herds:[{farmId:user==='mixed-sites'?id(8):siteId,name:'Herd QA'}],
    animalEvents:[],ponds:[],fishCycles:[],fishEvents:[]});
};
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
