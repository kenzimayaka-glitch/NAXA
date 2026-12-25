// Local-only Android interop. No cloud identity or business data.
import {createServer} from 'node:http';
import assert from 'node:assert/strict';
import {make} from '../../../web/naxa-hotel/server/reservation-concurrency.test.mjs';
import {openBookingP04Lab} from '../../../web/naxa-hotel/server/booking-p04-lab.mjs';
const token='android-isolated-fixture';
const handle=make(openBookingP04Lab({filename:':memory:'}));
const server = createServer(async(req,res)=>{
  try {
    const payload=[];
    for await(const chunk of req) payload.push(chunk);
    const response=await handle(new Request('http://127.0.0.1'+req.url,{
      method:req.method, headers:req.headers, body:Buffer.concat(payload)
    }));
    res.writeHead(response.status,Object.fromEntries(response.headers));
    res.end(await response.text());
  }catch {res.writeHead(500);res.end();}
});
server.listen(17863,'127.0.0.1',()=>console.log("Android lab ready"));
