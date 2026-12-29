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
    out=(await adb("adb",["shell","am","instrument","-w","-r","-e","stage",name,"-e","class","org.example.bindinglab."+(name==="defer"?"BoundaryTest":"BindingTest"),...pair,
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
const now=()=>1000+delta;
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
  lab.facts.enabled=true;
  lab.facts.eligible=true;
  lab.approve(uuid,fp);
  const held=async()=>{
    const grant=lab.identity();
    delta+=29998;
    return JSON.parse(Buffer.from(await stage("defer",grant),"base64").toString());
  };
  const a=await held();
  delta+=2;
  check(!lab.handle(a).ok&&!lab.handle(a).ok);
  const b=await held();
  delta+=1;
  check(!lab.handle({...b,unrecognized:true}).ok&&!lab.handle(b).ok);
  console.log("BINDING paired_android_deadline=refused replay=refused extra_field=refused retry=refused");
  const permit=lab.identity();
  delta+=29999;
  const stored=await stage("bind",permit);
  check(lab.summary().stored===stored&&lab.summary().generation===1);
  console.log("BINDING paired_android_last_ms=accepted clock=controlled");
  const waiting=JSON.parse(Buffer.from(await stage("held"),"base64").toString());
  lab.policyChange("scope",false);
  lab.policyChange("scope",true);
  check(!lab.facts.revoked&&lab.facts.epoch===3);
  check(!lab.handle(waiting).ok);
  check(await stage("denied")==="denied"&&lab.summary().generation===1);
  console.log("BINDING paired_android_restored_scope=pending_denied previous_receipt=denied no_business_session=1");
} finally {
  if(created)check(await stage("cleanup")==="removed");
  lab.close();server.close();
  console.log("BINDING local_keys_cleared="+created+" volatile_authority_disposed=true");
}
