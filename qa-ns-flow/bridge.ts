import { issue } from "./handover.mjs"
const check=(v,label)=>{if(!v)throw Error(label); console.log("PASS",label)}
const SERVICE_ROLE_KEY=crypto.randomUUID(), SUPABASE_URL="https://fixture.invalid"
const serviceHeaders=()=>({}), sha256=async()=>"", isLimited=async()=>false, recordAttempt=async()=>{}
const scope={p_request:crypto.randomUUID()}, user={id:crypto.randomUUID()}, login="NS-ABCDEF012345"
let state="empty", stored, bound="", writes=0, leases=0, outage=false
const ack=(await issue(SERVICE_ROLE_KEY,scope,user,async (op,p)=>{
 if(op!=="finish_code"||p.p_request!==scope.p_request||p.p_user!==user.id)throw Error("scope")
 state="issued";stored=p.p_digest
 return {status:"onboarding_required",created:true,login_id:login,organization_id:crypto.randomUUID(),activation_expires_at:new Date(Date.now()+600000).toISOString()}
})).body
check(Object.keys(ack).length===7&&ack.request_id===scope.p_request&&ack.ok&&ack.require_activation&&typeof ack.activation_code==="string"&&/^\d{6}$/.test(ack.activation_code),"receipt")
const accountByLoginId=async v=>["NS-OLD123",login].includes(v)
const personalStep=async(step,name,canonical,lease)=>{
 if(step==="reserve"){leases++;return {lease:"lease"}}
 if(step==="cancel"){leases--;return {ok:true}}
 if(step==="finish"&&canonical===login&&lease==="lease"){bound=name;leases--;return {ok:true}}
 return {native:name===bound?login:""}
}
const activationStep=async(step,id,digest,claim)=>{
 if(id!==login)return {ok:false}
 if(step==="scope")return {ok:state==="issued",request_id:scope.p_request}
 if(step==="claim"&&state==="issued"&&digest===stored){state="claimed";return {ok:true,user_id:user.id,claim:"c"}}
 if(step==="finish"&&state==="claimed"&&claim==="c"){state="activated";return {ok:true}}
 return {ok:false}
}
const fetch=async(url,opts)=>{
 if(url!==SUPABASE_URL+"/auth/v1/admin/users/"+user.id||opts.method!=="PUT"||opts.redirect!=="error")throw Error("destination")
 writes++;return {ok:!outage,json:async()=>user}
}
const call=patch=>activatePromoter({app_code:"naxa-services",action:"activate_promoter",identifier:ack.login_id,activation_code:ack.activation_code,personal_login:"atelier.test",new_password:crypto.randomUUID()+"Az2",...patch},new Request(SUPABASE_URL))
check(await nativeLogin("ns-old123")==="NS-OLD123","canonical historical")
check((await call({identifier:"NS-OLD123"})).status===400&&!writes,"historical login not converted")
check((await call({activation_code:Number(ack.activation_code)})).status===400&&!writes,"numeric rejected")
check((await call({personal_login:"NS-1234"})).status===400&&!writes,"alias namespace")
check((await call({personal_login:"at\u200felier.test"})).status===400&&!writes,"format control denied")
check((await call({activation_code:String((Number(ack.activation_code)+1)%1000000).padStart(6,"0")})).status===400&&leases===0&&!writes,"invalid and lease released")
check((await call({})).body.activated===true&&writes===1&&leases===0&&state==="activated","cross-handler activation and alias")
check(await nativeLogin("atelier.test")===login&&await nativeLogin(login)===login,"alias and immutable login")
check((await call({})).status===400&&writes===1,"consumed")
state="revoked"
check((await call({})).status===400&&writes===1,"revoked")
state="issued";outage=true
let review=false
try{await call({personal_login:""})}catch(e){review=e.message==="ACTIVATION_REVIEW"}
check(review&&state==="claimed"&&writes===2,"ambiguous rotation requires reconciliation")
check((await call({})).status===400&&writes===2,"no automatic retry")
