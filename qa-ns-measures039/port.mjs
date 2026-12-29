// Synthetic gateway contract only. No client API, credential, network or production register.
import { randomUUID } from "node:crypto"
const app = "naxa-services"
const fields = ["org", "member", "device", "session", "profile", "site", "generation"]
const same = (x,y) => fields.every(k=>typeof x[k]==="string" && x[k]!=="" && x[k]===y[k])
const exact = (x,keys) => Object.keys(x).sort().join(",") === keys.split(" ").sort().join(",")
const deny = () => { throw Error("UNAVAILABLE") }

// Product-owned authority reads the subject, installation, permission and event.
// Only opaque handles cross the boundary. No token or recipient supplied by a controller.
export function laboratory(authority, now) {
  const devices=new Map(), records=new Map(), reserved=new Set()
  function current(handle){
    const x=authority.session(handle)
    if(!x || x.app!==app || x.lab!==true || x.optIn!==true || !same(x,x) ||
       !Number.isSafeInteger(x.end) || x.end<=now())deny()
    return x
  }
  function active(handle,binding){
    const x=current(handle), b=devices.get(x.device)
    if(!b || !same(x,b) || binding!==b.id)deny()
    return x
  }
  function event(ref,x){
    const e=authority.event(ref)
    if(!e || e.app!==app || e.lab!==true || !same(e,x) || e.unread!==true ||
       !Number.isSafeInteger(e.end) || e.end<=now() || !authority.allowed(x,e))deny()
    return e
  }
  return {
    register(handle) {
      const x=current(handle), id=randomUUID()
      devices.set(x.device,{...x,id})
      return {ok:true,result:{registered:true,binding_id:id}}
    },
    revoke(handle,binding){
      const x=active(handle,binding)
      devices.delete(x.device)
    },
    prepare(handle,binding,ref){
      const x=active(handle,binding), e=event(ref,x)
      const key=JSON.stringify([app,x.org,x.site,x.member,x.device,ref])
      if(reserved.has(key))deny()
      const ttl=Math.min(120,Math.floor((Math.min(e.end,x.end)-now())/1000))
      if(ttl<1)deny()
      reserved.add(key)
      const delivery=randomUUID()
      records.set(delivery,{binding,ref,event:e.code,end:now()+ttl*1000,used:false})
      return {android:{ttl:ttl+"s"},data:{app_code:app,binding_id:binding,notification_id:delivery,event_code:e.code}}
    },
    resolve(handle,request){
      if(!exact(request,"app_code action binding_id notification_id") ||
          request.app_code!==app || request.action!=="resolve_push_v2")deny()
      const x=active(handle,request.binding_id), r=records.get(request.notification_id)
      if(!r || r.binding!==request.binding_id || r.used || r.end<=now())deny()
      r.used=true
      if(event(r.ref,x).code!==r.event)deny()
      return {ok:true,result:{allowed:true,binding_id:r.binding,notification_id:request.notification_id}}
    }
  }
}
