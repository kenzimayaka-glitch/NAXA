// Deno test without network permissions. Exercise the deployed handler's request contract.
Deno.test("Loyable maintenance binds a verified session to the exact installation", async () => {
  const originalServe = Deno.serve, originalFetch = globalThis.fetch;
  let handler!: (req: Request) => Promise<Response>;
  const calls: Record<string, unknown>[] = [];
  let revoked = false;
  const token = "fixture."+btoa(JSON.stringify({ session_id: "session-a" }))+".fixture";
  try {
    Object.assign(Deno,{serve:(fn: typeof handler)=>{handler=fn}});
    globalThis.fetch = async (input, init) => {
      const u = new URL(String(input));
      if (u.origin !== "http://127.0.0.1:54321") throw Error("Remote URL");
      const json = (v:unknown)=>Response.json(v);
      switch(u.pathname.split("/").at(-1)){
        case "user": return new Headers(init?.headers).get("authorization") === "Bearer "+token ? json({id:"user-a"}) : new Response("{}",{status:401});
        case "ns_accounts": return json([{id:"account-a",status:"active",password_change_required:false}]);
        case "ns_devices": return json(revoked ? [] : [{id:"device-a",account_id:"account-a",session_id:"session-a",revoked_at:null}]);
        case "ns_members": return json([{id:"member-a",org_id:"org-a",status:"active"}]);
        case "ns_member_scopes": return json([]);
        case "ly_bridge_ns_workspace": {
          const b=JSON.parse(String(init?.body)); calls.push(b);
          return json(b.p_installation==="install-a" && b.p_session==="session-a" && b.p_auth_user==="user-a" ? {ok:true} : null);
        }
        default: throw Error(u.pathname);
      }
    };
    await import("./index.ts");
    async function verify(expected:number, operation:string, installation="install-a", input:unknown={}, jwt=token) {
      const r=await handler(new Request("http://127.0.0.1/auth",{method:"POST",headers:{authorization:"Bearer "+jwt},body:JSON.stringify({app_code:"naxa-services",action:"loyable_maintenance",operation,input,device:{installation_id:installation}})}));
      if(r.status!==expected)throw Error(operation+" expected "+expected+" got "+r.status+" "+await r.text());
    }
    for(const op of ["missions","message","message_read","decide","quote"]){
      await verify(200,op);
      if(calls.at(-1)?.p_operation!==op)throw Error("operation");
    }
    await verify(403,"missions","install-b");
    await verify(403,"missions","");
    await verify(403,"unknown");
    await verify(400,"missions","install-a",[]);
    await verify(403,"missions","install-a",{},"invalid");
    revoked=true;
    await verify(403,"missions");
    if(calls.length!==6)throw Error("unexpected RPC count");
  } finally { Object.assign(Deno,{serve:originalServe});globalThis.fetch=originalFetch; }
});
