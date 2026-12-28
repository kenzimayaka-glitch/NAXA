import {isNaxaActivityProfile} from "./scope_contract.ts";
let role="promoter",authorized=true,site=true,posts=[],profile=null,discovery=false,legal=false,request=null,revoked=false,rotated=false,completed=false,limited=false,offline=false;
const account={id:"a",auth_user_id:"u",login_id:"NS-TEST01",status:"active"};
const audit=[],attempts=[];
const actorContext=async t=>t==="valid"?{member:{id:"m",org_id:"o",role_code:role},authUserId:"f",scopes:[{scope_type:"site",site_id:"s",can_read:true,can_manage:authorized},{scope_type:"organization",can_read:false,can_manage:authorized}]}:null;
const serviceHeaders=()=>({});
const accountByLoginId=async a=>a===account.login_id?account:null;
const activeMember=async()=>({id:"m2",org_id:"o"});
const personalStep=async(_,v)=>({native:v==="ATELIER.TEST"?account.login_id:null});
const temporaryPassword=()=>crypto.randomUUID();
const sha256=async v=>new Uint8Array(await crypto.subtle.digest("SHA-256",new TextEncoder().encode(v)));
const recordAttempt=async (...args)=>attempts.push(args[2]);
const isLimited=async()=>limited;
const activationStep=async(step,id)=>({ok:step==="revoke"&&id===account.login_id});
const adminSetPassword=async id=>{if(id!=="u")throw Error("target");rotated=true};
const auditAction=async(...args)=>audit.push(args[3]);
const check=(v,name)=>{if(!v)throw Error(name);console.log("PASS",name)};
async function rest(path,opt){
 if(offline)throw Error("offline");
 const table=path.split("?")[0],b=JSON.parse(opt.body??'{}')
 if(opt.method==="PATCH"){
  if(table==="ns_organizations"){profile=b.activity_profile;return [{id:"o"}]}
  if(table==="ns_members"){if(!discovery)discovery=b.discovery_completed_at;return []}
  if(table==="ns_devices"){revoked=true;return []}
  if(table==="ns_accounts")return []
  if(table==="ns_auth_recovery_requests"){completed=b.status==="completed";return []}
 }
 if(table==="ns_auth_recovery_requests"&&opt.method==="POST"){request=b;return []}
 if(table==="ns_auth_recovery_requests")return completed||!request?[]:[{...request,id:"r"}]
 if(table==="ns_accounts")return [account]
 if(table==="ns_member_scopes")return [{site_id:"s"}]
 if(table==="ns_sites")return site?[{id:"s"}]:[]
 if(table==="ns_workstations")return posts
 if(table==="ns_organizations")return [{id:"o",activity_profile:profile}]
 if(table==="ns_legal_acceptances")return legal?["terms","privacy"].map(document_type=>({document_type,document_version:"2026-11-v1"})):[]
 throw Error("unknown fixture "+table)
}
const step=()=>completeOnboardingStep({step:"discovery"},"valid")
check((await step()).status===409&&!discovery,"null activity")
role="staff"
check((await setOrganizationActivityProfile({activity_profile:"pressing"},"valid")).status===403,"unauthorized profile")
role="promoter"
check((await setOrganizationActivityProfile({activity_profile:"pressing"},"valid")).status===200&&profile==="pressing","promoter selection")
check((await step()).status===409&&!discovery,"missing legal confirmation")
legal=true;offline=true
check(await step().then(()=>false,e=>e.message==="offline")&&!discovery,"interruption")
offline=false
check((await step()).body.saved===true&&!!discovery,"saved discovery")
let stamp=discovery
check((await step()).body.saved===true&&discovery===stamp,"retry preserves timestamp")
const list=(s,t="valid")=>listWorkstations({site_id:s},t)
check((await list("s","invalid")).status===401,"session revoked")
check((await list("other")).status===403,"foreign site")
site=false;check((await list("s")).status===404,"inactive site")
site=true;check((await list("s")).body.workstations.length===0,"empty site")
posts=[{id:"w",site_id:"s",code:"W",name:"fixture",capacity:1,status:"active"}]
check((await list("s")).body.workstations[0].id==="w","workstation available")
const recover=identifier=>requestRecovery({identifier},new Request("https://fixture.invalid"))
let unknown=await recover("UNKNOWN")
check(!request,"unknown login")
const known=await recover("Atelier.test")
check(JSON.stringify(known)===JSON.stringify(unknown)&&request.account_id==="a"&&attempts.length===2,"alias recovery non-enumerating")
limited=true;check((await recover(account.login_id)).status===429,"throttle")
const finish=()=>completeRecovery({recovery_request_id:"r",identity_check_method:"fixture",identity_check_note:"Synthetic control only"},"valid")
role="staff";check((await finish()).status===403&&!rotated,"no privilege")
role="site_manager";authorized=false;check((await finish()).status===403&&!rotated,"no management scope")
authorized=true
check((await finish()).body.password_change_required&&rotated&&revoked&&completed&&audit.includes("account.password_reset"),"mock rotation, devices and audit")
check((await finish()).status===404,"no reset replay")
