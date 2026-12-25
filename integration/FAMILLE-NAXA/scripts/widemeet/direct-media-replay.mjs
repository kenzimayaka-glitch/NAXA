// Real local LiveKit, Edge, GoTrue, PostgREST and two synthetic browser devices.
// No public destination, no external credentials. A loopback WS port substitutes
// for the TLS terminator in this runner only.
import {createWideMeetDirectProxy} from "../../packages/media-core/widemeet-direct-proxy.mjs";
import {RoomServiceClient} from "livekit-server-sdk";
import {chromium} from "@playwright/test";
import {createServer} from "node:http";
import {readFile} from "node:fs/promises";
import {randomUUID} from "node:crypto";
import assert from "node:assert/strict";

export async function directMedia({auth,base,service,request,ok,login,pass,h,g,hs,gs,os}) {
 assert.equal(base,"http://127.0.0.1:54321");
 assert.equal(auth,"http://127.0.0.1:8000");
 const key=process.env.WM_DIRECT_LIVEKIT_API_KEY,secret=process.env.WM_DIRECT_LIVEKIT_API_SECRET;
 const origin="http://127.0.0.1:4173",upstream="http://127.0.0.1:7880";
 const sfu=new RoomServiceClient(upstream,key,secret),evicted=new Set();
 const proxy=createWideMeetDirectProxy({upstream,key,secret,supabaseUrl:base,serviceKey:service,
   allowedOrigins:new Set([origin]),onRemoved:(room,id)=>evicted.add(room+":"+id)});
const bundle=await readFile("node_modules/livekit-client/dist/livekit-client.umd.js");
const app=createServer((req,res)=>{if(req.url==="/sdk.js"){res.writeHead(200,{"Content-Type":"application/javascript"});res.end(bundle)}else{res.writeHead(200,{"Content-Type":"text/html"});res.end('<!doctype html><title>WideMeet media replay</title><script src="/sdk.js"></script><body></body>')}});
const listen=(s,p)=>new Promise((resolve,reject)=>{s.once("error",reject);s.listen(p,"127.0.0.1",resolve)});
const delay=ms=>new Promise(r=>setTimeout(r,ms));
async function until(fn,label,ms=25000){const end=Date.now()+ms;while(Date.now()<end){if(await fn())return;await delay(250)}throw Error("timeout: "+label)}
 const center=(t,name,data)=>ok(auth+"/identity",{action:"center-call-"+name,data},t);
 const grantStatus=async(t,data)=>(await request(auth+"/identity",{action:"center-call-grant",data},t)).status;
 let browser;
 const alt=await login(g);
 const {access_token:host}=hs,{access_token:guest}=gs;
 try {
  await listen(proxy.server,7881);
  await listen(app,4173);
  browser=await chromium.launch({headless:true,args:["--use-fake-device-for-media-stream","--use-fake-ui-for-media-stream","--autoplay-policy=no-user-gesture-required"]});
  const ctx=await browser.newContext({permissions:["camera","microphone"]});
  const a=await ctx.newPage(),b=await ctx.newPage();
  async function join(page,grant){
    await page.goto(origin);
    await page.evaluate(async ({token,kind})=>{
      const lk=window.LivekitClient,r=new lk.Room({adaptiveStream:false,dynacast:false});
      window.r=r;window.received=[];
      r.on(lk.RoomEvent.TrackSubscribed,t=>{
        window.received.push(t);
        const el=t.attach();el.autoplay=true;document.body.appendChild(el);
      });
      await r.connect("ws://127.0.0.1:7881",token);
      if(r.localParticipant.trackPublications.size) throw Error("Unexpected publication before explicit activation");
      await r.localParticipant.setMicrophoneEnabled(true);
      if(kind==="video")await r.localParticipant.setCameraEnabled(true);
    },grant);
  }
 async function seen(page,kind){return page.evaluate(async kind=>{for(const t of window.received){if(t.kind!==kind)continue;const stats=await t.getRTCStatsReport();if(stats)for(const x of stats.values())if(x.type==="inbound-rtp"&&x.bytesReceived>0&&(kind!=="video"||(x.framesDecoded??0)>0))return true}return false},kind)}
  for(const kind of ["audio","video"]){
    const id={call_id:randomUUID()}, room="wm-direct-"+id.call_id;
    await center(host,"request",{...id,peer_id:g.id,kind});
    assert.equal(await grantStatus(host,id),403);
    assert.equal(await grantStatus(guest,id),403);
    await center(guest,"accept",id);
    assert.equal(await grantStatus(alt.access_token,id),403);
    assert.equal(await grantStatus(os.access_token,id),403);
    assert.equal(await grantStatus(host,{...id,identity:g.id}),400);
    const hg=await center(host,"grant",id),gg=await center(guest,"grant",id);
    for(const [grant,subject] of [[hg,h.id],[gg,g.id]]){
      const claims=JSON.parse(Buffer.from(grant.token.split(".")[1],"base64url"));
      assert.equal(grant.kind,kind);
      assert.equal(grant.url,"wss://direct.local.invalid");
      assert.equal(claims.sub,subject);assert.equal(claims.video.room,room);
      assert.equal(claims.video.roomRecord,false);assert.equal(claims.video.canPublishData,false);
      assert.ok(grant.expires_at <= Date.now()+60000 && grant.expires_at>Date.now());
      assert.deepEqual(claims.video.canPublishSources,kind==="video"?["microphone","camera"]:["microphone"]);
    }
    pass("R05 "+kind+" grants bound to both accepted devices, denial before consent and for foreign or alternate sessions");
    await join(a,hg);await join(b,gg);
    await until(async()=>await seen(a,"audio") && await seen(b,"audio"),"two-way audio");
    if(kind==="video")await until(async()=>await seen(a,"video") && await seen(b,"video"),"two-way decoded video");
    pass("R05 two-way "+kind+" RTP on dedicated SFU with synthetic Chromium devices");
    if(kind==="audio")await center(host,"end",id);
    else await ok(auth+"/logout",{},guest);
    await until(async()=>evicted.has(room+":"+h.id)&&evicted.has(room+":"+g.id),"eviction on end or logout",15000);
    assert.equal((await sfu.listParticipants(room)).length,0);
    assert.equal(await grantStatus(host,id),403);
    const retry=await ctx.newPage();
    await retry.goto(origin);
    assert.equal(await retry.evaluate(async token=>{
      const r=new window.LivekitClient.Room();
      try{await r.connect("ws://127.0.0.1:7881",token);await r.disconnect();return false}catch{return true}
    },hg.token),true);
    assert.ok(hg.expires_at>Date.now(),"Revocation must be tested with a non-expired join token");
    await retry.close();
    pass("R05 both peers evicted, old unexpired grant rejected after "+(kind==="audio"?"call end":"peer logout"));
    await sfu.deleteRoom(room).catch(()=>{});
  }
 } finally {
   if(browser)await browser.close();
   await Promise.all([app,proxy.server].map(server=>new Promise(resolve=>server.close(resolve))));
 }
}
