import {execFile} from 'node:child_process';
import {promisify} from 'node:util';
import net from 'node:net';
import {isolated} from './authority.mjs';

const check=x=>{if(!x)throw Error("test assertion")};
const adb=promisify(execFile);
const stage=async (name,permit)=>{
  const pair=permit?['-e','broker',permit]:[];
  let out;
  try{
    out=(await adb("adb",["shell","am","instrument","-w","-r","-e","stage",name,...pair,
        "org.example.bindinglab.test/androidx.test.runner.AndroidJUnitRunner"],{timeout:60000})).stdout;
  }catch{throw Error("instrumentation bridge "+name)}
  const marker=out.match(/binding_result=([a-z0-9A-Z.+\/=-]+)/);
  if(!/OK \(1 test\)/.test(out)||!marker){
    const where=out.match(/BindingTest.kt:\d+/g)||[];
    const types=out.match(/[a-zA-Z.]+(?:Exception|Error)\b/g)||[];
    console.log("PHASE_FAILURE",name,where.slice(0,6),types.slice(0,3));
    throw Error("instrumentation failed");
  }
  return marker[1];
}
let delta=0;
const now=()=>Math.trunc(performance.now())+delta;
const lab=isolated(now);
const server=net.createServer(socket=>{
  socket.on("error",()=>socket.destroy());
  socket.setTimeout(10000,()=>socket.destroy());
  let once=false,buf="";
  socket.on("data",chunk=>{
    if(once)return;
    buf+=chunk.toString("ascii");
    if(buf.length>4096){socket.destroy();return}
    if(!buf.endsWith("\n"))return;
    once=true;
    try {socket.end(JSON.stringify(lab.handle(JSON.parse(buf)))+"\n")}
    catch {socket.destroy()}
  });
});
await new Promise((resolve,reject)=>server.once("error",reject).listen(39484,"127.0.0.1",resolve));
let created=false;
try {
  const [uuid,fp]=(await stage("create")).split(".");
  created=true;
  const unavailable=fn=>{let denied=false;try{fn()}catch{denied=true}check(denied)};
  unavailable(()=>lab.approve(uuid,fp));
  lab.facts.enabled=true;
  unavailable(()=>lab.approve(uuid,fp)); // local error is not eligibility
  lab.facts.eligible=true;
  unavailable(()=>lab.approve(uuid,'0'.repeat(64)));
  unavailable(()=>lab.approve(uuid+'x',fp));
  lab.approve(uuid,fp);
  for(const k of ["active","setupComplete","verifiedAccount","member","source","scope","independent","riskClear","available"]){
    lab.facts[k]=false;unavailable(()=>lab.identity());lab.facts[k]=true;
  }
  lab.facts.release="unapproved-19";unavailable(()=>lab.identity());lab.facts.release="TEST-ONLY";
  check(!lab.handle({op:"claim_admission",diagnostic:"I02"}).ok);
  console.log("BINDING default_off=1 local_error_insufficient=1 mismatch=2 identity_policy_checks=10 no_diagnostic_grant=1");
  const first=await stage("bind",lab.identity());
  const opening=lab.summary();
  check(first===opening.stored&&opening.generation===1);
  console.log("BINDING fresh_proof=1 single_use=1 challenge_replay_refused=1 remembered_hash_only=1");
  const renew=await stage("resume");
  const after=lab.summary();
  check(renew!==first&&renew===after.stored&&after.generation===2);
  check(opening.sid===after.sid&&opening.end===after.end);
  console.log("BINDING new_invocation=1 authenticated_vault=1 tamper_denied=1 install_mismatch=1 altered_proof=1 wrong_key=1");
  console.log("BINDING rotated=1 same_session=1 same_deadline=1 stale_challenge_denied=1 old_receipt_denied=1 replay_denied=1");
  check(await stage("requests")==="pending");
  const [a,b]=lab.summary().reviews;
  check(lab.review(a,"ASK_HELP")&&!lab.review(a,"ASK_HELP"));
  check(!lab.review(b,"ASK_HELP")&&!lab.review(b,"CHECK_EQUIPMENT"));
  check(lab.summary().states.join(",")==="reviewed-no-execution,cancelled");
  console.log("BINDING sensitive_denied=10 pending_requests=2 reviewed_without_effect=1 substitution_denied=1 duplicate_review_denied=1");
  const held=async()=>JSON.parse(Buffer.from(await stage("held"),"base64").toString());
  for(const key of ["actor","site","role","org","release","scope","available","riskClear","active","independent","verifiedAccount","member"]){
    const t=await held(),old=lab.facts[key];lab.facts[key]=typeof old==="string"?"other":false;
    check(!lab.handle(t).ok);lab.facts[key]=old;check(!lab.handle(t).ok);
  }
  const late=await held();
  delta+=45001;check(!lab.handle(late).ok);
  console.log("BINDING invalidated_inflight=12 consumed_denials=12 expired=1");
  const t=await held();lab.revoke();
  check(!lab.handle(t).ok);
  check(await stage("denied")==="denied");
  lab.facts.revoked=false;
  check(await stage("denied")==="denied");
  check(lab.summary().generation===2);
  console.log("BINDING in_flight_withdrawn=1 post_withdrawal_denied=1 epoch_not_revivable=1 no_business_session=1");
} finally {
  if(created)check(await stage("cleanup")==="removed");
  lab.close();server.close();
  console.log("BINDING local_keys_cleared="+created+" volatile_authority_disposed=true");
}
