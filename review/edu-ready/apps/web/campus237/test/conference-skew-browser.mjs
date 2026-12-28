// Two synthetic browser contexts. Only the runner's loopback socket is used.
import {privateConferences} from '../server/private-conference.mjs';
import {createServer} from 'node:http';
import {once} from 'node:events';
import {spawn} from 'node:child_process';
import {randomUUID} from 'node:crypto';
import {readFile,mkdtemp,rm} from 'node:fs/promises';
import {tmpdir} from 'node:os';
import {join} from 'node:path';
import assert from 'node:assert/strict';
assert.equal(process.env.GITHUB_ACTIONS,'true');
const until=Date.now()+45000;
const seats=['teacher','student'].map(role=>({role,actor:randomUUID(),device:randomUUID(),grant:randomUUID(),
  session:randomUUID(),epoch:randomUUID(),id:randomUUID(),child:role==='student'?'sample':null,school:'lab',
  ticket:'approved',expiresAt:until,expiry:until}));
let approved=true;
const svc=privateConferences({authorise:async(a,b)=>approved && a.actor===seats[0].actor && b.actor===seats[1].actor});
const room=svc.create({teacher:seats[0],student:seats[1],until});
const call=(i,operation,sdp)=>svc.conference(seats[i],seats[i],{room,operation,sdp});
await call(1,'wait');
await call(0,'admit');
const ids=[randomUUID(),randomUUID()];
const received=new Set(),ended=new Set();
let finish,fail;
const result=new Promise((resolve,reject)=>{finish=resolve;fail=reject});
const timer=setTimeout(()=>fail(Error('TIMEOUT counts '+received.size+' '+ended.size)),35000);
const run=async (i,capability)=>{
  const realNow=Date.now.bind(Date);
  Date.now=()=>realNow()+(i?84000:-84000);
  const send=async (operation,sdp)=>{
    const r=await fetch('/'+capability,{method:'POST',body:JSON.stringify({operation,sdp})});
    if(!r.ok)throw Error();
    return r.json();
  };
  try {
    const {joinConference}=await import('/private-conference.mjs');
    const v=document.createElement('video');
    v.muted=true;v.autoplay=true;document.body.append(v);
    const c=document.createElement('canvas');c.width=160;c.height=100;
    const draw=c.getContext('2d');
    let frame=0;
    setInterval(()=>{draw.fillStyle=i?'#0055f4':'#ed2518';draw.fillRect(0,0,160,100);
      draw.fillStyle='white';draw.fillRect(frame++%150,85,6,6)},65);
    const stream=c.captureStream(12);
    const controller=await joinConference({stream,mentor:i===0,remoteVideo:v,signal:send,
      onClose:()=>{if(stream.getTracks().every(t=>t.readyState==='ended')&&!v.srcObject)void send('ended')}});
    const view=document.createElement('canvas').getContext('2d');
    const monitor=setInterval(async()=>{
      if(v.readyState<2)return;
      view.drawImage(v,0,0);
      const [red,,blue]=view.getImageData(20,20,1,1).data;
      if(i?red>180&&blue<80:blue>180&&red<80) {
        clearInterval(monitor);
        await send('pixel');
      }
    },100);
  }catch{await send('failed')}
};
const server=createServer(async(req,res)=>{
  res.setHeader('cache-control','no-store');
  try{
    if(['/private-conference.mjs','/conference-window.mjs'].includes(req.url)&&req.method==='GET'){
      res.setHeader('content-type','text/javascript');
      return res.end(await readFile(new URL('../src'+req.url,import.meta.url)));
    }
    const i=ids.indexOf(req.url.slice(1));
    if(i<0)throw Error();
    if(req.method==='GET'){
      res.setHeader('content-type','text/html');
      res.setHeader('referrer-policy','no-referrer');
      return res.end('<body><script type=module>('+run.toString()+')('+i+',"'+ids[i]+'")</script>');
    }
    if(req.method!=='POST')throw Error();
    let raw='';
    for await(const part of req){raw+=part;if(raw.length>65536)throw Error()}
    const {operation,sdp}=JSON.parse(raw);
    if(operation==='failed')fail(Error('BROWSER_START'));
    else if(operation==='pixel'){
      received.add(i);
      if(received.size===2)approved=false;
    }else if(operation==='ended'){
      ended.add(i);
      if(ended.size===2)finish();
    }else return res.end(JSON.stringify(await call(i,operation,sdp)));
    res.end('{}');
  }catch{res.writeHead(403);res.end('{}')}
});
server.listen(0,'127.0.0.1');await once(server,'listening');
const dir=await mkdtemp(join(tmpdir(),'edu-window-'));
const children=[];
try{
  for(let i=0;i<2;i++){
    const cp=spawn('google-chrome',['--headless=new','--no-first-run','--disable-background-networking',
      '--disable-dev-shm-usage','--disable-gpu','--user-data-dir='+join(dir,String(i)),
      'http://127.0.0.1:'+server.address().port+'/'+ids[i]],{stdio:'ignore'});
    cp.on('error',()=>fail(Error('BROWSER_UNAVAILABLE')));
    cp.once('exit',code=>{if(ended.size<2)fail(Error('BROWSER_EXIT '+code))});
    children.push(cp);
  }
  await result;
  assert.equal(received.size,2);
  assert.equal(ended.size,2);
  await assert.rejects(call(0,'poll'));
  await assert.rejects(call(1,'poll'));
  console.log('EDU_RTC isolated synthetic teacher -84s and student +84s, 2 remote colours, 2 local stops, both polls refused after withdrawal');
}finally{
  clearTimeout(timer);
  for(const cp of children)cp.kill();
  server.close();server.closeAllConnections();
  await rm(dir,{recursive:true,force:true,maxRetries:5,retryDelay:350});
}
