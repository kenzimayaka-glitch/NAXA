// Local-only Android interop. No cloud identity or business data.
import {createServer} from 'node:http';
import {make} from '../../../web/naxa-hotel/server/reservation-concurrency.test.mjs';
import {openBookingP04Lab} from '../../../web/naxa-hotel/server/booking-p04-lab.mjs';
let dropFirst=true,dropRestart=true;
const handle=make(openBookingP04Lab({filename:process.env.SUITE_DB||':memory:'}));
const server = createServer(async(req,res)=>{
  try {
    const payload=[];
    for await(const chunk of req) payload.push(chunk);
    const response=await handle(new Request('http://127.0.0.1'+req.url,{
      method:req.method, headers:req.headers, body:Buffer.concat(payload)
    }));
    // Simulate a lost acknowledgement after persisting, only for this test stay.
    if(response.status===200 && (dropFirst || dropRestart)) {
      const body=await response.clone().json();
      if(body.confirmed===true && ((dropFirst&&body.arrival==='2027-03-04')||(dropRestart&&body.arrival==='2027-04-04'))) {
        if(body.arrival==='2027-03-04') dropFirst=false; else dropRestart=false;
        res.writeHead(503);
        res.end();
        return;
      }
    }
    res.writeHead(response.status,Object.fromEntries(response.headers));
    res.end(await response.text());
  }catch {res.writeHead(500);res.end();}
});
server.listen(17863,'127.0.0.1',()=>console.log("Android lab ready"));
