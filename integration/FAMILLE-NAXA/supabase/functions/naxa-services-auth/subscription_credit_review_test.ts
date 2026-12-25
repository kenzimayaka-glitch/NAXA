// The real Edge handler runs with synthetic auth and RPC transport, without network access.
Deno.test("Bénéficiaire · retry, pending review, rejection and revocation", async()=>{
 const originalServe=Deno.serve,originalFetch=globalThis.fetch;
 let handle!:(req:Request)=>Promise<Response>;
 const device=crypto.randomUUID(),candidate=crypto.randomUUID(),user=crypto.randomUUID(),session=crypto.randomUUID();
 const token="fixture."+btoa(JSON.stringify({session_id:session}))+".fixture";
 let down=true,revoked=false,status="review",calls=0;
 const check=(ok:boolean,msg:string)=>{if(!ok)throw Error(msg)};
 try{
  Object.assign(Deno,{serve:(fn:typeof handle)=>{handle=fn}});
  globalThis.fetch=async(input,init)=>{
   const url=new URL(String(input)),op=url.pathname.split("/").at(-1);
   check(url.origin==="http://127.0.0.1:54321","external call");
   if(op==="user")return Response.json({id:user});
   if(op==="ns_subscription_admin_devices"){
    for(const [field,value] of Object.entries({id:device,auth_user_id:user,session_id:session,active:'true',sms_capture_allowed:'true'}))
     check(url.searchParams.get(field)==="eq."+value,"missing scope "+field);
    return Response.json(revoked?[]:[{id:device,channel:"mtn_momo",destination_reference:"237690000072"}]);
   }
   const data=JSON.parse(String(init?.body));
   check(data.p_device===device&&data.p_admin===user&&data.p_session===session,"scope");
   if(op==="ns_subscription_ingest_credit"){
    calls++;
    check(data.p_amount===3000&&data.p_ref==="TEST1234"&&!String(init?.body).includes("received"),"credit contract");
    if(down)throw Error("offline");
    return Response.json({status:"pending"});
   }
   if(op==="ns_subscription_review_list")return Response.json([{id:candidate,status}]);
   check(op==="ns_subscription_review_reject"&&data.p_candidate===candidate&&data.p_reason==="wrong_amount","rejection");
   status="rejected";return Response.json({status});
  };
  await import("./index.ts");
  async function request(action:string,input:Record<string,unknown>,expected:number){
   const response=await handle(new Request("http://127.0.0.1:54321/auth",{method:"POST",headers:{authorization:"Bearer "+token},body:JSON.stringify({app_code:"naxa-services",action:"subscription_admin_"+action,device_id:device,...input})}));
   check(response.status===expected,action+" expected "+expected+" got "+response.status);
   return response.json();
  }
  const now=new Date(),time=new Date(+now+3600000).toISOString().slice(0,19).replace('T',' ');
  const credit={capture_source:'sms_receiver',sender_origin_id:'MobileMoney',captured_at:now.toISOString(),
   sms:"You have received 3 000,00 XAF from Fixture (237690000071) to your Mobile Money account at "+time+". Financial transaction ID: TEST-1234"};
  await request('device_status',{},200);
  await request('capture',{...credit,sms:credit.sms+" OTP 0123"},422);
  await request('capture',credit,409);
  down=false;
  check((await request('capture',credit,200)).capture_result.status==='pending','no isolated activation');
  check((await request('review_list',{},200)).review_result[0].status==='review','pending review');
  await request('review_reject',{candidate_id:candidate,reason_code:"wrong_amount"},200);
  check((await request('review_list',{},200)).review_result[0].status==='rejected','rejection persistence');
  revoked=true;
  await request('capture',credit,403);await request('device_status',{},403);
  check(calls===2,"unexpected write");
 }finally{Object.assign(Deno,{serve:originalServe});globalThis.fetch=originalFetch}
});
