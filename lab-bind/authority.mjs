// Independent demonstration, single in-memory authority, no deployment adapter.
import {createHash, createPublicKey, randomBytes, verify} from "node:crypto";
const id=()=>randomBytes(32).toString("hex");
export const hash=v=>createHash("sha256").update(v).digest("hex");
const check=v=>{if(v!==true)throw Error("denied")};
const fixed=(o,names)=>check(!!o && Object.getPrototypeOf(o)===Object.prototype &&
    Object.keys(o).sort().join(" ")===names.split(" ").sort().join(" ") &&
    Object.values(o).every(x=>typeof x==="string"&&x.length<=1024));
const valid=x=>typeof x==="string"&&/^[a-f0-9]{64}$/.test(x);
const LIMITS=new Set(["ASK_HELP","CHECK_EQUIPMENT"]);

// Private controller is held only by the host. The transport exposes handle() alone.
export function isolated(now) {
  const facts={enabled:false,active:true,setupComplete:true,verifiedAccount:true,member:true,source:true,
     scope:true,independent:true,eligible:false,riskClear:true,available:true,revoked:false,epoch:1,
     actor:id(),org:id(),site:id(),role:id(),release:"TEST-ONLY",app:"isolated.local.example"};
  const allowed=()=>facts.enabled===true&&facts.active===true&&facts.setupComplete===true&&
     facts.verifiedAccount===true&&facts.member===true&&facts.source===true&&facts.scope===true&&
     facts.independent===true&&facts.eligible===true&&facts.riskClear===true&&facts.available===true&&
     facts.revoked===false&&facts.release==="TEST-ONLY"&&facts.app==="isolated.local.example";
  const bounds=()=>hash(JSON.stringify([facts.actor,facts.org,facts.site,facts.role,facts.release,facts.app,facts.epoch]));
  const audience="LIMITED-DEMO-ONLY/v1";
  let candidate,approved,permit,session;
  let pending=new Map(), attempts=0,closed=false;
  const queue=new Map();
  const live=(s,t)=>!!s&&s.valid===true&&s.context===bounds()&&t>=s.issued&&t<s.end;
  function start(req){
    const t=now();check(allowed()&&!!approved&&approved.context===bounds()&&req.device===approved.device);
    check(++attempts<=50);
    const op=req.purpose;let sid,generation,deadline,identityEnd=Infinity;
    if(op==="BIND"){
      const p=permit;permit=undefined;
      check(!session&&!!p&&p.context===bounds()&&p.key===approved.key&&p.digest===hash(req.credential)&&
        t>=p.start&&t<p.end);
      sid=id();generation=0;deadline=t+600000;identityEnd=p.end;
    }else{
      check(op==="RESUME"||LIMITS.has(op));
      check(live(session,t)&&session.key===approved.key&&session.device===req.device);
      check(session.refresh===hash(req.credential));
      sid=session.sid;generation=session.generation;deadline=session.end;
    }
    const nonce=id(),end=Math.min(t+45000,deadline,identityEnd);
    const body=JSON.stringify({audience,purpose:op,nonce,device:req.device,key:approved.key,
       context:bounds(),sid,generation,issued:t,expires:end});
    pending.set(nonce,{body,op,sid,generation,context:bounds(),key:approved.key,device:req.device,t,end,deadline});
    return {ok:true,body};
  }
  function finish(req) {
    const p=pending.get(req.nonce);
    pending.delete(req.nonce); // consume any recognized finish before validating its proof
    fixed(req,"op nonce proof");
    const t=now();
    check(!!p&&allowed()&&p.context===bounds()&&p.key===approved.key&&p.device===approved.device);
    check(t>=p.t&&t<p.end);
    const sig=Buffer.from(req.proof,"base64");
    check(sig.length>=64&&sig.length<=80&&sig.toString("base64")===req.proof);
    check(verify("sha256",Buffer.from(p.body),approved.pub,sig));
    if(p.op==="BIND"){
      check(!session);
      session={sid:p.sid,key:p.key,device:p.device,issued:t,end:p.deadline,
               context:p.context,generation:0,valid:true};
    }else{
      check(live(session,t)&&session.sid===p.sid&&session.generation===p.generation);
    }
    if(LIMITS.has(p.op)){
      check(queue.size<2);
      const rid=id();
      queue.set(rid,{sid:p.sid,reason:p.op,until:p.end,key:p.key,context:p.context,state:"pending"});
      return {ok:true,state:"pending-independent-review"};
    }
    check(p.op==="BIND"||p.op==="RESUME");
    const fresh=id();
    session.refresh=hash(fresh);
    session.generation++;
    return {ok:true,profile:"possession-only",receipt:fresh,until:session.end};
  }
  function handle(q){
    try {
      check(!closed);
      if(q.op==="offer"){
        fixed(q,"op device spki");
        check(!candidate&&!approved&&/^[a-f0-9-]{36}$/.test(q.device));
        const der=Buffer.from(q.spki,"base64");
        const pub=createPublicKey({format:"der",type:"spki",key:der});
        check(pub.asymmetricKeyType==="ec"&&pub.asymmetricKeyDetails.namedCurve==="prime256v1"&&
            pub.export({format:"der",type:"spki"}).equals(der));
        candidate={device:q.device,key:hash(der),pub};
        return {ok:true,state:"untrusted"};
      }
      if(q.op==="start"){fixed(q,"op device purpose credential");check(valid(q.credential));return start(q)}
      if(q.op==="finish"){check(valid(q.nonce));return finish(q)}
      return {ok:false};
    }catch{return {ok:false}}
  }
  return {facts,handle,
    approve(device,key){
      check(allowed()&&!!candidate&&!approved&&device===candidate.device&&key===candidate.key);
      approved={...candidate,context:bounds()};candidate=undefined;
    },
    identity(){
      check(allowed()&&!!approved&&approved.context===bounds()&&!session);
      const n=id(),t=now();
      permit={start:t,end:t+30000,key:approved.key,context:bounds(),digest:hash(n)};
      return n;
    },
    review(record,reason){
      const r=queue.get(record);
      if(!r||r.state!=="pending")return false;
      r.state="cancelled";
      if(!allowed()||!live(session,now())||r.sid!==session.sid||r.context!==bounds()||
         r.key!==session.key||now()>=r.until||r.reason!==reason||!LIMITS.has(reason))return false;
      r.state="reviewed-no-execution";return true;
    },
    policyChange(field,value){
      check(["scope","member","active","riskClear","independent","verifiedAccount","setupComplete"].includes(field));
      check(typeof value==="boolean");
      if(facts[field]!==value){facts[field]=value;facts.epoch++}
    },
    revoke(){
      facts.revoked=true;facts.epoch++;
      if(session)session.valid=false;
      pending.clear();permit=undefined;
      for(const item of queue.values())if(item.state==="pending")item.state="cancelled";
    },
    summary(){return {pending:[...pending.keys()],reviews:[...queue.keys()],
      states:[...queue.values()].map(x=>x.state),generation:session?.generation,
      issued:session?.issued,end:session?.end,stored:session?.refresh,sid:session?.sid}},
    close(){closed=true;pending.clear();queue.clear();candidate=approved=permit=session=undefined}
  }
}
