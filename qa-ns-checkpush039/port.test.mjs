import { test } from "node:test"
import assert from "node:assert/strict"
import {laboratory} from "./port.mjs"
function fixture(){
  let now=0
  const x={org:"o",member:"m",device:"d",session:"s",profile:"p",site:"a",generation:"1",end:500000,app:"naxa-services",lab:true,optIn:true}
  const e={...x,unread:true,code:"pressing_ready"}
  const service=laboratory({session:h=>h==="session"&&x,event:r=>r==="event"&&e,allowed:(s,m)=>m.code==="pressing_ready"},()=>now)
  const id=service.register("session").result.binding_id
  const msg=service.prepare("session",id,"event")
  const req={action:"resolve_push_v2",app_code:x.app,binding_id:id,notification_id:msg.data.notification_id}
  return {x,e,service,id,msg,req,resolve:()=>service.resolve("session",req),advance:()=>{now=120000}}
}
test("data only, authority, unique delivery and unique open",()=>{
 const {msg,service,id,resolve}=fixture()
 assert.equal(msg.android.ttl,"120s")
 assert.deepEqual(Object.keys(msg),["android","data"])
 assert.deepEqual(Object.keys(msg.data).sort(),["app_code","binding_id","event_code","notification_id"])
 assert.throws(()=>service.prepare("session",id,"event"))
 assert.equal(resolve().result.allowed,true)
 assert.throws(resolve)
})
test("substitution after dispatch",()=>{
 for(const field of ["org","member","device","session","profile","site","generation","app"]){
   const {x,resolve}=fixture()
   x[field]="other"
   assert.throws(resolve)
 }
})
test("decline, expiry, replacement, revoke",()=>{
 for(const mutate of [f=>f.x.optIn=false,f=>f.e.unread=false,f=>f.x.lab=false,f=>f.e.code="unknown",
        f=>f.advance(),f=>f.service.register("session"),f=>f.service.revoke("session",f.id)]){
    const f=fixture()
    mutate(f)
    assert.throws(f.resolve)
 }
})
test("no routing or free text",()=>{
 for(const field of ["route","token","url","title","body","recipient"]){
   const {req,resolve}=fixture()
   req[field]="other"
   assert.throws(resolve)
 }
})
test("valid delivery reference from a different binding cannot be substituted",()=>{
 const left=fixture(),right=fixture()
 left.req.notification_id=right.req.notification_id
 assert.throws(left.resolve)
 assert.equal(right.resolve().result.allowed,true)
})
