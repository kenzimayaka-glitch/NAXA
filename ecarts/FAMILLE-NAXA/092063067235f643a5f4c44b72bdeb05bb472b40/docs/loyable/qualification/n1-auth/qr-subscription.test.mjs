import test from "node:test";
import assert from "node:assert/strict";
import {createLoyableAuth} from "./adapter.mjs";

for(const role of ["owner","tenant"]) for(const paid of [false,true,null]){
 test("QR subscription "+role+" "+paid,async()=>{
  const id=crypto.randomUUID(),org=crypto.randomUUID(),code=crypto.randomUUID();
  const token="e30."+Buffer.from(JSON.stringify({sub:id,session_id:id})).toString("base64url")+".fixture";
  const calls=[];
  const handler=createLoyableAuth({url:"https://fixture.invalid",anonKey:"fixture",serviceKey:"fixture",fetcher:async(url,opts)=>{
   const table=new URL(url).pathname.split("/").pop();
   calls.push(table);
   if(table==="ly_bill_active"){
    assert.equal(JSON.parse(opts.body).p_org,org);
    return Response.json(paid);
   }
   const data={
    user:{id},ly_auth_accounts:[{id,org_id:role==="owner"?org:id,role_code:role,discovery_completed:true,tour_completed:true}],
    ly_auth_orgs:[{id:org,name:"B"}],ly_auth_devices:[{id}],ly_auth_personal_tenants:[{id}],
    ly_auth_sticker_funding:[],ly_auth_landlord_qr:[{org_id:org,code}],
    ly_auth_tenant_memberships:[{id,landlord_org_id:org,site_id:id,state:"active"}],ly_auth_sites:[{name:"A"}]
   };
   if(!(table in data)) throw Error(table);
   return Response.json(data[table]);
  }});
  const body={app_code:"loyable",device:{installation_id:id},...(role==="owner"?{action:"landlord_qr_status"}:{action:"tenant_memberships",landlord_code:code})};
  const res=await handler(new Request("https://fixture.invalid/",{method:"POST",headers:{Authorization:"Bearer "+token},body:JSON.stringify(body)}));
  const result=await res.json();
  assert.equal(res.status,200,calls.join(","));
  if(role==="owner") assert.equal(result.code,paid===true?code:null);
  else {
   assert.equal(result.focused,paid===true);
   assert.equal(result.memberships.length,paid===true?1:0);
   assert.equal(calls.includes("ly_auth_tenant_memberships"),paid===true);
  }
  assert.ok(calls.includes("ly_bill_active"));
 });
}
